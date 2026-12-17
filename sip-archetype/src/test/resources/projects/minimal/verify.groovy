// createDemoAdapter defaults to n: the demo connectors and the SIP Cloud config must have been removed
def project = new File(basedir, "project/minimal-adapter")
def connectors = new File(project, "src/main/java/com/example/sip/minimal/connectorgroups/erp/connectors")
assert !new File(connectors, "GetLaureateByIdOutConnector.java").exists()
assert !new File(project, "src/main/resources/sip-cloud-config.yaml").exists()
