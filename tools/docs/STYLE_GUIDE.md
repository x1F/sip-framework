# Documentation style guide

These rules apply to every page of the documentation site, under `docs/` and `docs-snapshot/`. Follow them when you
add a page or change one. A reviewer can check each rule by reading the page source.

This guide is not part of the site itself. Paths below are relative to the repository root.

## Language and tone

- Write in English only.
- Address the reader as "you", in the present tense.
- Write steps as imperatives: "Add the dependency", not "The dependency should be added".

## Headings

- Every page has exactly one H1, and it is the page title on the first heading line.
- Sections start at H2. Each further level is exactly one deeper than its parent: an H2 contains
  H3s, an H3 contains H4s. Never skip a level, for example from H2 straight to H4.
- Use `#` headings only. Do not underline headings with `===` or `---`, and do not use HTML heading
  tags.
- Keep a heading's text stable once other pages link to it. The anchor is generated from the text,
  so renaming a heading breaks every link to it.

## Code fences

- Every fenced code block has a language tag. Use exactly one of these tags:

  | Tag          | Use it for                                                                |
  |--------------|---------------------------------------------------------------------------|
  | `java`       | Java source                                                               |
  | `yaml`       | YAML, including Spring configuration files                                |
  | `xml`        | XML, including Maven POM snippets                                         |
  | `json`       | JSON                                                                      |
  | `properties` | Java `.properties` files                                                  |
  | `shell`      | commands typed into a terminal; not `bash`, `sh` or `console`             |
  | `text`       | anything else: HTTP requests, console output, log lines, ASCII structures |
  | `plantuml`   | diagrams (see [Diagrams](#diagrams))                                      |

- A fence without a tag, or with a tag outside this list, is an error.

## Class, annotation and method names

- Every SIP Framework class, annotation or method named in prose or in a snippet exists in the
  `src/main` sources of one of the framework's modules. Spell it exactly as in the source, including
  case, for example `@IntegrationScenario`, `@InboundConnector` or `ConnectorProcessor`.
- Before you name a type, look it up in the source. Do not name types from memory, from an older
  release or from an adapter project.
- Names from other libraries, such as Apache Camel or Spring Boot, are spelled as in that library.

## Configuration keys

- Write configuration keys exactly as the framework binds them, in the form used by the shipped
  `*-default-config.yaml` files of the modules: dot-separated and in kebab-case, for example
  `sip.core.metrics.external-endpoint-health-check.enabled`.
- A few keys in the shipped defaults are camelCase, such as the formatter options under
  `sip.core.tracing.exchange-formatter`, for example `showHeaders` and `showExchangeId`. Write them
  as they are, and say that they are camelCase where a reader would otherwise expect kebab-case. Do
  not normalise them.
- Every public key used on a page also appears in the configuration reference,
  `docs/reference/configuration.md`. When you document a new key, add it there too.

## Links

- Link to other pages of this site with a relative path to the Markdown file, for example
  `[Building adapters](../guides/building-adapters.md)` or `../guides/security.md#authentication`.
  Never use an absolute URL of the published site for one of its own pages.
- The documentation build checks relative links and their anchors, so a broken one fails the build.
- External links, including the x1F product page and the Javadoc, are absolute. This rule does not
  apply to them.

## One adapter model

- Pages describe the adapter structure (integration scenarios, connectors, connector groups and
  composite processes) as *the* way to build a SIP adapter.
- No page offers hand-written Camel route builder classes, or turning the structure off, as an
  alternative.
- The name SIP gives this structure is explained once, in the introduction of Building adapters
  (`docs/guides/building-adapters.md`). Outside Java package names, no other page uses it, and no
  page file name or navigation title contains it.

## Diagrams

- Use **ASCII** in a `text` fence for structures that are text by nature: directory trees and YAML
  key hierarchies.
- Use **PlantUML** in a `plantuml` fence, wrapped in `@startuml` and `@enduml`, for anything with
  boxes and arrows: system context, component views, flows, sequences and dependency graphs.
- The fence tag is `plantuml`, **never `puml`**. The site's diagram renderer does not recognise
  `puml`, so such a block is published as plain source instead of a diagram. Do not use `uml` or
  `mermaid` either: `plantuml` is the only diagram tag.
- Put each diagram inline, in the page where it is used. There are no separate diagram files.
- Write one sentence before each diagram that says what it shows. The page then still makes sense
  to someone who reads the source in the repository, where the diagram is not rendered.

### Diagram theme

Every diagram uses the x1F diagram theme in `tools/docs/plantuml.config`. The build adds that file
in front of every diagram, so a diagram gets its look from the theme and sets none of its own.

- The theme draws black text and 1 px black lines on white boxes, on a white background, with no
  shadows and one sans-serif font. A box that contains other boxes is filled light grey
  (`#F2F2F2`), and so are notes and the separators in sequence diagrams. Lifelines and note
  borders are mid grey (`#808080`).
- **No colours inline.** A diagram contains no `skinparam`, no `<style>` block and no colour,
  neither as `#rrggbb` nor as a colour name such as `#white` or `red`. If a diagram needs a look
  the theme does not offer, change the theme so that every diagram gets it.
- To draw attention to one element, give it the `<<highlight>>` stereotype, for example
  `rectangle "Your adapter" as adapter <<highlight>>`. It is drawn with a black fill, white text
  and a Neon Yellow (`#DCFF4A`) border. The stereotype name is not shown in the diagram. This is
  the only way Neon Yellow gets into a diagram.
- **At most one highlighted element per diagram.** Most diagrams need none. Highlight an element
  only when the reader should find it first, such as their own adapter among the framework
  modules.

## Terminology

Use one spelling per concept. In running text, concepts are lower case; product names are written
exactly as below. Terms marked "developer-only" belong in the developer pages, not in the
decision-maker overview.

| Term | Meaning | Developer-only | Avoid |
|---|---|---|---|
| adapter | An application built with the SIP Framework that connects external systems. It contains one or more integration scenarios. | no | — |
| connector | Holds one external endpoint and represents one integration side. It is inbound or outbound and translates to and from the CDM. | no | "Connector" in running text |
| connector group | Groups the connectors that belong to the same external system. | yes | "Connector Group", "Connector group" |
| integration scenario | Links connectors into one flow, usually one concrete operation, and defines the CDM that flow uses. | no | "Integration Scenario" in running text |
| composite process | Combines several integration scenarios into one flow, with order, conditions, loops and mappings between CDMs. | yes | "Composite Process" in running text |
| common domain model (CDM) | The shared data model of an integration scenario, understood by every connector taking part in it. Write it out on first use on a page, then "CDM". | yes | "common data model", "canonical data model" |
| orchestration | The custom behaviour you add at the predefined points of connectors, integration scenarios and composite processes. | yes | — |
| connector extension | A step attached to the request or response flow of a connector (`ConnectorExtension`). | yes | — |
| connector processor | A connector extension that works on the payload of each individual call (`ConnectorProcessor`). | yes | "Connector Processor" in running text |
| SIP Framework | The open-source framework these pages describe. | no | "SIP framework" |
| SIP Cloud Framework | Licensed addition to the SIP Framework. Adapters need it to communicate with the SIP Cockpit. | no | "premium version of the SIP framework" |
| SIP Cockpit | Licensed overview of all adapters: status, history and early warning. It runs on-premise or in the customer's cloud stack. | no | "Cockpit" without "SIP" on first use |
| SIP IntelliJ Plugin | Licensed plugin for IntelliJ IDEA. It shows the adapter structure, flags errors against the SIP concepts and creates components. | no | "IntelliJ plugin" as the product name |
| SIP as a Service | x1F hosts and manages the customer's SIP adapters and SIP Cockpit. | no | — |
