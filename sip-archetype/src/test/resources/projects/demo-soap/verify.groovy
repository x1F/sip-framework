// createDemoAdapter=y: the demo connectors must have been generated
def project = new File(basedir, "project/demo-adapter")
def connectors = new File(project, "src/main/java/com/example/sip/demo/connectorgroups/erp/connectors")
assert new File(connectors, "GetLaureateByIdOutConnector.java").exists()
assert new File(connectors, "GetNobelPrizeByYearAndCategoryOutConnector.java").exists()
