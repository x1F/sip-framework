#!/usr/bin/env bash
#
# migrate-sip-adapter.sh - migrate a SIP Adapter to SIP 5.0.0
#
# Run from the root of the application (or pass -d <dir>). Steps:
#   1. Text replacements in pom.xml, Java/Kotlin/Groovy sources, XML/YAML route and bean
#      files and .properties files:
#        - framework version bump (parent POM or property, optional)
#        - ObjectMapper -> JsonMapper (the framework API now uses JsonMapper)
#        - com.fasterxml.jackson.* -> tools.jackson.* (annotations stay), Jackson 3 type and
#          exception renames, JavaTimeModule / WRITE_DATES_AS_TIMESTAMPS boilerplate removed
#        - Jackson, Camel (camel-jackson3, camel-test-*-junit6) and Spring Boot starter renames
#        - @MockBean/@SpyBean -> @MockitoBean/@MockitoSpyBean, @JsonComponent -> @JacksonComponent
#        - spring.jackson.read/write.* -> spring.jackson.json.read/write.*
#      Idempotent: running it again on migrated code changes nothing.
#   2. Report of the things that need a human (printed with file:line)
#   3. Optional compile check (--verify)
#
# All edits are in place: run it on a clean git working tree and review `git diff`.
#
# Requirements: bash, perl 5, grep. Maven only for --verify.
# Windows: run from Git Bash or WSL.

set -euo pipefail

# New framework version. Leave empty to skip the version bump.
FRAMEWORK_VERSION="5.0.0"
# groupId:artifactId of the framework parent POM.
FRAMEWORK_PARENT="one.x1f.sip.foundation:sip-starter-parent"
# Maven property holding the framework version, if the adapter uses one.
FRAMEWORK_VERSION_PROPERTY="${FRAMEWORK_VERSION_PROPERTY:-}"

FRAMEWORK_PARENT_GROUP_ID=""
FRAMEWORK_PARENT_ARTIFACT_ID=""
if [[ -n "$FRAMEWORK_PARENT" ]]; then
  if [[ "$FRAMEWORK_PARENT" != *:* ]]; then
    echo "FRAMEWORK_PARENT must be groupId:artifactId, got '$FRAMEWORK_PARENT'" >&2
    exit 2
  fi
  FRAMEWORK_PARENT_GROUP_ID="${FRAMEWORK_PARENT%%:*}"
  FRAMEWORK_PARENT_ARTIFACT_ID="${FRAMEWORK_PARENT#*:}"
fi

# Java package of JacksonDataFormat in camel-jackson3.
CAMEL_JACKSON3_PACKAGE="${CAMEL_JACKSON3_PACKAGE:-org.apache.camel.component.jackson3}"

# ---------------------------------------------------------------- options
PROJECT_DIR="."
OM_TO_JM=1
VERIFY=0
FORCE=0

usage() {
  cat <<'EOF'
Usage: migrate-app.sh [options]

  -d, --dir <path>        Project root (default: current directory)
      --keep-objectmapper Do not rename ObjectMapper to JsonMapper
      --verify            Run `mvn compile test-compile` at the end
      --force             Run even if the git working tree has uncommitted changes
  -h, --help              Show this help

Environment: FRAMEWORK_VERSION, FRAMEWORK_PARENT (groupId:artifactId), FRAMEWORK_VERSION_PROPERTY,
             CAMEL_JACKSON3_PACKAGE, MVN (default: ./mvnw if present, else mvn)
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -d|--dir) PROJECT_DIR="$2"; shift 2 ;;
    --keep-objectmapper) OM_TO_JM=0; shift ;;
    --verify) VERIFY=1; shift ;;
    --force) FORCE=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Unknown option: $1" >&2; usage; exit 2 ;;
  esac
done

cd "$PROJECT_DIR"
[[ -f pom.xml ]] || { echo "No pom.xml in $(pwd). Run from the project root or use -d." >&2; exit 1; }
command -v perl >/dev/null || { echo "perl is required." >&2; exit 1; }

if [[ -z "${MVN:-}" ]]; then
  if [[ -x ./mvnw ]]; then MVN=./mvnw; else MVN=mvn; fi
fi

step() { printf '\n==> %s\n' "$*"; }

# ---------------------------------------------------------------- git safety check
if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  if [[ -n "$(git status --porcelain)" && $FORCE -eq 0 ]]; then
    echo "Uncommitted changes found. Commit or stash them first, or use --force." >&2
    exit 1
  fi
else
  echo "Warning: not a git repository; there is no easy way to undo the changes." >&2
  [[ $FORCE -eq 1 ]] || { echo "Use --force to continue anyway." >&2; exit 1; }
fi

# ---------------------------------------------------------------- 1. text replacements
step "Applying replacements"
perl - "." "$OM_TO_JM" "$CAMEL_JACKSON3_PACKAGE" "$FRAMEWORK_VERSION_PROPERTY" "$FRAMEWORK_VERSION" \
     "$FRAMEWORK_PARENT_GROUP_ID" "$FRAMEWORK_PARENT_ARTIFACT_ID" <<'PERL'
use strict;
use warnings;
use File::Find;

my ($root, $om2jm, $camel_pkg, $fw_prop, $fw_ver, $fw_pg, $fw_pa) = @ARGV;
my %skip_dir = map { $_ => 1 } qw(target .git .idea .mvn node_modules build out);
my ($touched, $total) = (0, 0);

sub n { my $c = shift; return $c ? $c : 0 }

# Fully qualified names: used in code and in XML/YAML route or bean files.
sub fqcn_rules {
    my ($s) = @_;
    my $n = 0;
    if ($om2jm) {
        $n += n($s =~ s/\b(?:com\.fasterxml\.jackson|tools\.jackson)\.databind\.ObjectMapper\b/tools.jackson.databind.json.JsonMapper/g);
    }
    $n += n($s =~ s/\bcom\.fasterxml\.jackson\.(databind|core|dataformat|datatype|module)\./tools.jackson.$1./g);
    $n += n($s =~ s/\borg\.apache\.camel\.component\.jacksonxml\./org.apache.camel.component.jackson3xml./g);
    $n += n($s =~ s/\borg\.apache\.camel\.component\.jackson\./$camel_pkg./g);
    $n += n($s =~ s/\borg\.apache\.camel\.test\.junit5\./org.apache.camel.test.junit6./g);
    $n += n($s =~ s/\borg\.apache\.camel\.test\.spring\.junit5\./org.apache.camel.test.spring.junit6./g);
    $n += n($s =~ s/\borg\.apache\.camel\.test\.main\.junit5\./org.apache.camel.test.main.junit6./g);
    return ($s, $n);
}

sub code_rules {
    my ($s) = @_;
    my $n = 0;

    # Exceptions (unique Jackson names, safe to rename everywhere)
    $n += n($s =~ s/\bcom\.fasterxml\.jackson\.core\.JsonProcessingException\b/tools.jackson.core.JacksonException/g);
    $n += n($s =~ s/\bJsonProcessingException\b/JacksonException/g);
    $n += n($s =~ s/\bcom\.fasterxml\.jackson\.databind\.JsonMappingException\b/tools.jackson.databind.DatabindException/g);
    $n += n($s =~ s/\bJsonMappingException\b/DatabindException/g);

    # Serializer types: only in files importing Jackson's (Kafka has classes with the same names)
    my %ser = (JsonSerializer => 'ValueSerializer', JsonDeserializer => 'ValueDeserializer',
               SerializerProvider => 'SerializationContext');
    for my $old (sort keys %ser) {
        next unless $s =~ /\bcom\.fasterxml\.jackson\.databind\.$old\b/;
        my $new = $ser{$old};
        $n += n($s =~ s/\bcom\.fasterxml\.jackson\.databind\.$old\b/tools.jackson.databind.$new/g);
        $n += n($s =~ s/(?<![\w.])$old\b/$new/g);
    }

    # ObjectMapper -> JsonMapper (only in files that import Jackson's ObjectMapper)
    if ($om2jm && $s =~ /\b(?:com\.fasterxml\.jackson|tools\.jackson)\.databind\.ObjectMapper\b/) {
        $n += n($s =~ s/\b(?:com\.fasterxml\.jackson|tools\.jackson)\.databind\.ObjectMapper\b/tools.jackson.databind.json.JsonMapper/g);
        $n += n($s =~ s/(?<![\w.])ObjectMapper\b/JsonMapper/g);
    }

    # java.time / Jdk8 / parameter-names modules are built into Jackson 3
    my $mods = qr/(?:JavaTimeModule|Jdk8Module|ParameterNamesModule)/;
    $n += n($s =~ s/^[ \t]*import\s+com\.fasterxml\.jackson\.(?:datatype\.jsr310\.JavaTimeModule|datatype\.jdk8\.Jdk8Module|module\.paramnames\.ParameterNamesModule)\s*;?[ \t]*\r?\n//mg);
    $n += n($s =~ s/^[ \t]*[\w.]+\.registerModule\(\s*new\s+$mods\(\s*\)\s*\)\s*;?[ \t]*\r?\n//mg);
    $n += n($s =~ s/(?<=\))\s*\.(?:registerModule|addModule)\(\s*new\s+$mods\(\s*\)\s*\)//g);

    # ISO dates are the Jackson 3 default
    my $wd = qr/SerializationFeature\.WRITE_DATES_AS_TIMESTAMPS/;
    $n += n($s =~ s/^[ \t]*[\w.]+\.(?:disable\(\s*$wd\s*\)|configure\(\s*$wd\s*,\s*false\s*\))\s*;[ \t]*\r?\n//mg);
    $n += n($s =~ s/(?<=\))\s*\.(?:disable\(\s*$wd\s*\)|configure\(\s*$wd\s*,\s*false\s*\))//g);

    # Spring Boot 4
    $n += n($s =~ s/\borg\.springframework\.boot\.test\.mock\.mockito\.MockBean\b/org.springframework.test.context.bean.override.mockito.MockitoBean/g);
    $n += n($s =~ s/\borg\.springframework\.boot\.test\.mock\.mockito\.SpyBean\b/org.springframework.test.context.bean.override.mockito.MockitoSpyBean/g);
    $n += n($s =~ s/\@MockBean\b/\@MockitoBean/g);
    $n += n($s =~ s/\@SpyBean\b/\@MockitoSpyBean/g);
    $n += n($s =~ s/\borg\.springframework\.boot\.jackson\.JsonComponent\b/org.springframework.boot.jackson.JacksonComponent/g);
    $n += n($s =~ s/\@JsonComponent\b/\@JacksonComponent/g);

    # Package renames (after the specific rules above)
    my $m;
    ($s, $m) = fqcn_rules($s);
    $n += $m;

    # Drop imports that are no longer used
    for my $cls (qw(SerializationFeature)) {
        my $uses = () = $s =~ /\b$cls\b/g;
        if ($uses == 1) {
            $n += n($s =~ s/^[ \t]*import\s+[\w.]+\.$cls\s*;?[ \t]*\r?\n//mg);
        }
    }

    # Remove duplicate imports created by the renames
    my %seen;
    $s =~ s{^([ \t]*import\s+[\w.*]+\s*;?[ \t]*)(\r?\n)}{
        my ($line, $nl) = ($1, $2);
        (my $key = $line) =~ s/\s+//g;
        $seen{$key}++ ? do { $n++; '' } : $line . $nl
    }mge;

    return ($s, $n);
}

sub pom_rules {
    my ($s) = @_;
    my $n = 0;

    # Modules built into Jackson 3: remove the dependency
    $n += n($s =~ s{[ \t]*<dependency>\s*<groupId>com\.fasterxml\.jackson\.(?:datatype|module)</groupId>\s*<artifactId>(?:jackson-datatype-jsr310|jackson-datatype-jdk8|jackson-module-parameter-names)</artifactId>(?:(?!</dependency>).)*</dependency>[ \t]*\r?\n?}{}gs);

    # Jackson group ids (jackson-annotations keeps com.fasterxml.jackson.core)
    $n += n($s =~ s{<groupId>com\.fasterxml\.jackson\.core</groupId>(\s*<artifactId>)(?!jackson-annotations<)}{<groupId>tools.jackson.core</groupId>$1}g);
    $n += n($s =~ s{<groupId>com\.fasterxml\.jackson\.(dataformat|datatype|module|jakarta\.rs|jaxrs)</groupId>}{<groupId>tools.jackson.$1</groupId>}g);
    $n += n($s =~ s{<groupId>com\.fasterxml\.jackson</groupId>(\s*<artifactId>jackson-bom</artifactId>)}{<groupId>tools.jackson</groupId>$1}g);
    # 2.x versions on Jackson 3 artifacts: drop them, Spring Boot manages Jackson 3
    $n += n($s =~ s#(<groupId>tools\.jackson[\w.]*</groupId>\s*<artifactId>[\w.-]+</artifactId>)\s*<version>\s*(?:2\.[^<]*|\$\{jackson[^<]*)</version>#$1#g);

    # Camel artifacts (plain and -starter)
    my %camel = (
        'camel-jackson'            => 'camel-jackson3',
        'camel-jacksonxml'         => 'camel-jackson3xml',
        'camel-jackson-avro'       => 'camel-jackson3-avro',
        'camel-jackson-protobuf'   => 'camel-jackson3-protobuf',
        'camel-test-junit5'        => 'camel-test-junit6',
        'camel-test-spring-junit5' => 'camel-test-spring-junit6',
        'camel-test-main-junit5'   => 'camel-test-main-junit6',
    );
    for my $old (sort keys %camel) {
        my $new = $camel{$old};
        $n += n($s =~ s{<artifactId>\Q$old\E(-starter)?</artifactId>}{"<artifactId>$new" . ($1 // '') . "</artifactId>"}ge);
    }

    # Spring Boot 4 starter renames
    my %boot = (
        'spring-boot-starter-web'                    => 'spring-boot-starter-webmvc',
        'spring-boot-starter-oauth2-resource-server' => 'spring-boot-starter-security-oauth2-resource-server',
        'spring-boot-starter-oauth2-client'          => 'spring-boot-starter-security-oauth2-client',
    );
    for my $old (sort keys %boot) {
        $n += n($s =~ s{<artifactId>\Q$old\E</artifactId>}{<artifactId>$boot{$old}</artifactId>}g);
    }

    # Framework version bump
    if ($fw_prop && $fw_ver) {
        $n += n($s =~ s{<\Q$fw_prop\E>(?!\Q$fw_ver\E<)[^<]*</\Q$fw_prop\E>}{<$fw_prop>$fw_ver</$fw_prop>}g);
    }
    if ($fw_pg && $fw_pa && $fw_ver) {
        # <parent> block of the framework: groupId, artifactId, version in any order
        $s =~ s{(<parent>(?:(?!</parent>).)*</parent>)}{
            my $p = $1;
            if ($p =~ m{<groupId>\s*\Q$fw_pg\E\s*</groupId>} && $p =~ m{<artifactId>\s*\Q$fw_pa\E\s*</artifactId>}) {
                $n += n($p =~ s{<version>\s*(?!\Q$fw_ver\E\s*<)[^<]*</version>}{<version>$fw_ver</version>});
            }
            $p
        }se;
    }
    return ($s, $n);
}

sub logback_rules {
    my ($s) = @_;
    my $n = 0;
    $n += n($s =~ s{(<encoder\b[^>]*?\bclass\s*=\s*["'])\Qone.x1f.sip.foundation.core.translate.logging.SIPPatternLayoutEncoder\E(["'])}{${1}one.x1f.sip.foundation.core.logging.SIPPatternLayoutEncoder${2}}g);
    return ($s, $n);
}

sub props_rules {
    my ($s) = @_;
    my $n = 0;
    $n += n($s =~ s/^([ \t]*)spring\.jackson\.(read|write)\./${1}spring.jackson.json.$2./mg);
    return ($s, $n);
}

sub process {
    my ($path, @rules) = @_;
    open(my $in, '<:raw', $path) or do { warn "Cannot read $path: $!\n"; return };
    local $/;
    my $orig = <$in>;
    close $in;
    my ($s, $count) = ($orig, 0);
    for my $rule (@rules) {
        my $m;
        ($s, $m) = $rule->($s);
        $count += $m;
    }
    return if $s eq $orig;
    open(my $out, '>:raw', $path) or do { warn "Cannot write $path: $!\n"; return };
    print $out $s;
    close $out;
    $touched++;
    $total += $count;
    printf "  %-70s %d change(s)\n", $path, $count;
}

find({
    no_chdir   => 1,
    preprocess => sub { grep { !($skip_dir{$_} && -d "$File::Find::dir/$_") } @_ },
    wanted     => sub {
        my $p = $File::Find::name;
        return unless -f $p;
        if ($p =~ m{(?:^|/)pom\.xml$})                 { process($p, \&pom_rules) }
        elsif ($p =~ /\.(?:java|kt|groovy)$/)          { process($p, \&code_rules) }
        elsif ($p =~ /\.properties$/)                  { process($p, \&props_rules, \&fqcn_rules) }
        elsif ($p =~ m{(?:^|/)logback[\w-]*\.xml$}) { process($p, \&logback_rules, \&fqcn_rules) }
        elsif ($p =~ /\.(?:xml|ya?ml)$/)               { process($p, \&fqcn_rules) }
    },
}, $root);

print "  $touched file(s) updated, $total change(s)\n";
PERL

# ---------------------------------------------------------------- 2. report
step "Things to check by hand"

GREP_OPTS=(-rnE --exclude-dir=target --exclude-dir=.git --exclude-dir=node_modules --exclude-dir=build)
found_any=0
check() {
  local title="$1" pattern="$2"; shift 2
  local out
  out="$(grep "${GREP_OPTS[@]}" "$@" -e "$pattern" . 2>/dev/null || true)"
  if [[ -n "$out" ]]; then
    found_any=1
    printf '\n-- %s\n' "$title"
    printf '%s\n' "$out" | head -n 25
    local lines; lines=$(printf '%s\n' "$out" | wc -l | tr -d ' ')
    (( lines > 25 )) && printf '   ... %s more\n' "$((lines - 25))"
  fi
  return 0
}

SRC=(--include=*.java --include=*.kt --include=*.groovy)
check "Jackson 2 references left (annotations are fine)" \
      'com\.fasterxml\.jackson\.(databind|core|dataformat|datatype|module)' "${SRC[@]}" --include=*.xml --include=*.yml --include=*.yaml --exclude=pom.xml
pom_leftovers="$(find . -name pom.xml -not -path '*/target/*' -exec perl -0777 -ne '
  while (/<groupId>(com\.fasterxml\.jackson[\w.]*)<\/groupId>\s*<artifactId>([\w.-]+)<\/artifactId>/g) {
    next if $2 eq "jackson-annotations";
    my $line = 1 + (() = substr($_, 0, $-[0]) =~ /\n/g);
    print "$ARGV:$line:$1:$2\n";
  }' {} \;)"
if [[ -n "$pom_leftovers" ]]; then
  found_any=1
  printf '\n-- Jackson 2 artifacts left in pom.xml (jackson-annotations is fine)\n%s\n' "$pom_leftovers"
fi
check "Mapper mutators: Jackson 3 mappers are immutable, use JsonMapper.builder() or rebuild()" \
      '\.(registerModule|registerModules|setSerializationInclusion|setDefaultPropertyInclusion|setDateFormat|setPropertyNamingStrategy|setTimeZone|findAndRegisterModules|enable|disable|configure)\(' "${SRC[@]}"
check "Jackson2ObjectMapperBuilder: replace with JsonMapperBuilderCustomizer" \
      'Jackson2ObjectMapperBuilder' "${SRC[@]}"
check "MappingJackson2HttpMessageConverter: replace with JacksonJsonHttpMessageConverter" \
      'MappingJackson2HttpMessageConverter' "${SRC[@]}"
check "Feature constants moved to DateTimeFeature / EnumFeature in Jackson 3" \
      '(SerializationFeature|DeserializationFeature)\.(WRITE_DATES|WRITE_DURATIONS|READ_DATE|ADJUST_DATES|WRITE_ENUMS|READ_ENUMS|READ_UNKNOWN_ENUM)' "${SRC[@]}"
check "Camel JSON shorthand creates its own mapper and bypasses JacksonSupport" \
      'JsonLibrary\.Jackson' "${SRC[@]}" --include=*.xml --include=*.yaml --include=*.yml
check "Camel 4.22: {{...}} placeholders in toD/enrich URIs are no longer resolved at runtime" \
      '(toD|enrich)\(.*\{\{' "${SRC[@]}"
check "RestTemplate / TestRestTemplate are deprecated in Spring Boot 4.2" \
      '\b(TestRestTemplate|RestTemplate)\b' "${SRC[@]}"
check "spring.jackson.read/write in YAML: move under spring.jackson.json" \
      '^\s*(read|write):' --include=application*.yml --include=application*.yaml
check "Explicit Jackson versions in pom.xml: let Spring Boot manage Jackson 3" \
      '<jackson[.-][A-Za-z.-]*version>' --include=pom.xml

[[ $found_any -eq 0 ]] && echo "  Nothing found."

# ---------------------------------------------------------------- 3. verify
if [[ $VERIFY -eq 1 ]]; then
  step "Compiling (mvn compile test-compile)"
  "$MVN" -B -q -DskipTests compile test-compile && echo "  Compile OK"
fi

step "Done. Review the changes with: git diff"