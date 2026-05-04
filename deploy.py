import logging
from truefoundry.deploy import (
    Autoshutdown,
    NodeSelector,
    Resources,
    Service,
    Build,
    Port,
    DockerFileBuild,
    GitSource,
    LocalSource,
)

logging.basicConfig(level=logging.INFO)

service = Service(
    name="workflow-orchestrator",
    image=Build(
        # Set build_source=LocalSource(local_build=False), in order to deploy code from your local.
        # With local_build=False flag, docker image will be built on cloud instead of local
        # Else it will try to use docker installed on your local machine to build the image
        build_source=GitSource(
            repo_url="https://bitbucket.org/automationanywhere/cil-data-flow-executor",
            ref="c203a352ab135c003e61c10e6f441354614163b0",
            branch_name="feature/spring-with-temporal",
        ),
        build_spec=DockerFileBuild(
            dockerfile_path="./workflow-orchestrator/Dockerfile",
            build_context_path="./",
        ),
    ),
    resources=Resources(
        cpu_request=2.0,
        cpu_limit=2.0,
        memory_request=4000,
        memory_limit=4000,
        ephemeral_storage_request=500,
        ephemeral_storage_limit=500,
        node=NodeSelector(capacity_type="spot_fallback_on_demand"),
    ),
    ports=[
        Port(
            port=8080,
            protocol="TCP",
            expose=True,
            app_protocol="http",
            host="tfy-test-usw2-ee.my.automationanywhere.digital",
            path="/workflow-orchestrator/",
        )
    ],
    env={"TEMPORAL_SERVICE_URL": "10.19.126.164:7233"},
    workspace_fqn="tfy-aws-test-usw2-ee:context-intelligence-dev-ws",
    replicas=1.0,
    auto_shutdown=Autoshutdown(wait_time=900),
)


service.deploy(
    workspace_fqn="tfy-aws-test-usw2-ee:context-intelligence-dev-ws", wait=False
)
