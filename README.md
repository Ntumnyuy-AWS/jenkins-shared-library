# Jenkins Shared Library

A reusable Jenkins Shared Library created alongside the **Task Manager** CI/CD project. It demonstrates how to move common pipeline functionality out of individual `Jenkinsfile` files and into a centrally maintained library.

Repository: [jenkins-shared-library](https://github.com/Ntumnyuy-AWS/jenkins-shared-library)

## Why use a Shared Library?

Without a Shared Library, teams often duplicate the same pipeline code across repositories. This makes maintenance harder: a correction may need to be repeated in several projects.

A Shared Library centralizes reusable pipeline steps, Groovy helper classes, and supporting resources. Jenkins pipelines can then consume those capabilities.

## Repository structure

```text
jenkins-shared-library/
├── vars/
│   ├── buildDockerImage.groovy
│   └── loadDeploymentConfig.groovy
├── src/
│   └── org/
│       └── company/
│           └── docker/
│               └── DockerHelper.groovy
└── resources/
    └── config/
        └── deployment.yaml
```

### What each directory is for

| Directory | Purpose |
|---|---|
| `vars/` | Defines globally accessible Pipeline steps. A file such as `buildDockerImage.groovy` can be called as `buildDockerImage(...)` when it defines `call()`. |
| `src/` | Holds reusable Groovy classes, organized by package. |
| `resources/` | Holds non-code files such as YAML, templates, and scripts that Pipeline code can load with `libraryResource()`. |

## Included functionality

### 1. Build a Docker image

File: `vars/buildDockerImage.groovy`

The `buildDockerImage(imageName, imageTag)` step:

- Uses `DockerHelper` to format the versioned image name.
- Creates a second image tag using `latest`.
- Runs `docker build` from the current Jenkins workspace.
- Prints a message when the build completes.

Example:

```groovy
buildDockerImage('nsairun/task-manager-pipeline', '7')
```

This builds and tags:

```text
nsairun/task-manager-pipeline:7
nsairun/task-manager-pipeline:latest
```

**Prerequisites:** The Jenkins agent executing this step must have access to a Docker CLI and a Docker daemon, and the workspace must contain a valid Dockerfile and build context. This step builds images; it does not log in to a registry or push images.

### 2. Docker image-name helper

File: `src/org/company/docker/DockerHelper.groovy`

The helper class provides two static methods:

- `formatImageName(imageName, imageTag)` returns `imageName:imageTag`.
- `getLatestImageName(imageName)` returns `imageName:latest`.

Keeping this formatting logic in a class makes it independently reusable and keeps the Pipeline step focused on orchestration.

### 3. Load deployment configuration

File: `vars/loadDeploymentConfig.groovy`

The `loadDeploymentConfig()` step reads `resources/config/deployment.yaml` using Jenkins' `libraryResource()` Pipeline step, logs the loaded content, and returns it as a String.

Example:

```groovy
def deploymentConfig = loadDeploymentConfig()
```

The resource currently contains example Task Manager application, Docker image, and deployment settings. Loading the YAML only reads and returns its contents; it does **not** deploy the application or create containers.

## Configure the library in Jenkins

1. Open **Manage Jenkins → System** (the exact menu label can vary by Jenkins version).
2. Find **Global Pipeline Libraries** and add a library.
3. Set the library name to `jenkins-shared-library`.
4. Set the default version to `main`.
5. Under **Modern SCM**, select **Git** and use this repository URL:

   `https://github.com/Ntumnyuy-AWS/jenkins-shared-library.git`

6. Save the configuration.

The repository is public, so Git credentials are not required for read access. If credentials are configured, use an appropriate GitHub credential—not a Docker Hub credential.

## Use the library in a Jenkinsfile

Load the library at the top of a Jenkinsfile:

```groovy
@Library('jenkins-shared-library') _

pipeline {
    agent any

    stages {
        stage('Docker Build') {
            steps {
                script {
                    buildDockerImage(
                        'nsairun/task-manager-pipeline',
                        env.BUILD_NUMBER
                    )
                }
            }
        }
    }
}
```

The name inside `@Library(...)` must match the **Name** configured under Global Pipeline Libraries. The underscore tells Jenkins to load the library without assigning it to a variable.

To load the YAML resource, call:

```groovy
def deploymentConfig = loadDeploymentConfig()
```

## How it is used in the Task Manager project

The library is configured in Jenkins and consumed by the Task Manager Multibranch Pipeline. The project's Jenkinsfile calls `buildDockerImage(...)` rather than calling the Docker build method in its project-local `scripts/pipelineLogic.groovy`.

The existing pipeline-local logic remains responsible for the other project-specific operations, including application build/test, packaging, initialization, and Docker Hub publishing.

## Important notes

- The Docker build step tags the image with both the supplied tag and `latest`. Repeated builds can therefore replace the `latest` tag.
- The library does not currently implement Docker registry authentication or image publishing.
- The deployment YAML is an example resource, not an active deployment manifest.
- Consumers using a pinned library version must update that version to receive later library changes. A centrally maintained library does not automatically update a consumer that remains pinned to an older revision.
- Treat changes to shared functions carefully: one change can affect every pipeline that consumes the updated library version.
- Avoid placing passwords, access tokens, or other secrets in this repository. Use Jenkins Credentials for secrets.

## Future improvements

- Add automated tests for the Groovy helper and Pipeline steps.
- Add input validation for Docker image names and tags.
- Introduce explicit library releases or version tags.
- Add reusable steps for other common pipeline operations when more projects need them.
- Parse and validate the deployment YAML when a real deployment workflow is introduced.

## Related project

Task Manager Jenkins pipeline: [Ntumnyuy-AWS/task-manager-jenkins](https://github.com/Ntumnyuy-AWS/task-manager-jenkins)
