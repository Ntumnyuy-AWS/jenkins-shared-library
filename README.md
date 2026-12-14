# Jenkins Shared Library

A reusable Jenkins Shared Library built alongside the **Task Manager CI/CD project**. It moves common pipeline operations out of an application's `Jenkinsfile` and into centrally maintained Groovy steps.

Repository: [jenkins-shared-library](https://github.com/Ntumnyuy-AWS/jenkins-shared-library)

## Why use a Shared Library?

A Shared Library helps avoid copying the same pipeline logic into multiple repositories. Reusable steps can be maintained in one place and consumed by Jenkins pipelines.

This library currently demonstrates three practical capabilities:

- Building Docker images with both a build-number tag and a `latest` tag.
- Testing SSH connectivity to an EC2 instance using Jenkins-managed SSH credentials.
- Deploying a selected Docker image to an EC2 instance through Docker Compose.

It also contains a YAML deployment resource that can be loaded by a pipeline step.

## Repository structure

```text
jenkins-shared-library/
├── vars/
│   ├── buildDockerImage.groovy
│   ├── deployToEc2.groovy
│   ├── loadDeploymentConfig.groovy
│   └── testEc2Connection.groovy
├── src/
│   └── org/
│       └── company/
│           └── docker/
│               └── DockerHelper.groovy
└── resources/
    └── config/
        └── deployment.yaml
```

| Directory | Purpose |
|---|---|
| `vars/` | Pipeline steps that Jenkins exposes as global functions. |
| `src/` | Reusable Groovy classes, organized by package. |
| `resources/` | Supporting files, such as YAML configuration, loaded with `libraryResource()`. |

## Pipeline steps

### 1. Build a Docker image

File: `vars/buildDockerImage.groovy`

Usage:

```groovy
buildDockerImage('nsairun/task-manager', env.IMAGE_TAG)
```

The step uses `DockerHelper` to create two tags and runs Docker build from the current Jenkins workspace:

- `nsairun/task-manager:<BUILD_NUMBER>`
- `nsairun/task-manager:latest`

The Jenkins agent must have access to a Docker CLI, a Docker daemon, and a workspace containing the application's Dockerfile and build context.

This step builds the images; Docker Hub authentication and pushing are handled separately by the application pipeline.

### 2. Test the EC2 SSH connection

File: `vars/testEc2Connection.groovy`

Usage:

```groovy
testEc2Connection(
    'EC2_PUBLIC_IP',
    'ubuntu',
    'aws-ec2-ssh'
)
```

The step uses the Jenkins SSH Agent plugin and the configured SSH credential to connect to the remote host. It runs `whoami` and `hostname` as a basic connectivity check.

The Jenkins environment must have:

- The SSH Agent plugin installed.
- A Jenkins SSH private-key credential with the ID supplied to the function.
- The EC2 host key already present in the configured `known_hosts` file.
- Network access to the EC2 instance on TCP port 22.

Do not place private keys or passphrases in the repository.

### 3. Deploy the application to EC2

File: `vars/deployToEc2.groovy`

Usage:

```groovy
deployToEc2(
    'EC2_PUBLIC_IP',
    'ubuntu',
    'aws-ec2-ssh',
    env.DOCKER_IMAGE,
    env.IMAGE_TAG,
    '/home/ubuntu/task-manager-deployment'
)
```

The step:

1. Combines the image repository and tag.
2. Opens an SSH session using the configured Jenkins SSH credential.
3. Changes to the deployment directory on EC2.
4. Pulls the requested image for the Compose `app` service.
5. Recreates only the application service using `docker compose up -d --no-deps app`.

The remote Compose file must use the `DOCKER_IMAGE` environment variable for the application image, for example:

```yaml
services:
  app:
    image: ${DOCKER_IMAGE}
```

The deployment function passes the versioned image name to the remote Compose commands. The `--no-deps` option avoids restarting the MySQL dependency during an application-only deployment.

**Deployment assumptions:**

- The deployment directory and Compose file already exist on EC2.
- The remote user can run Docker Compose with `sudo`.
- The EC2 instance can pull the image from Docker Hub. If the repository is private, configure registry authentication securely on EC2 before deployment.
- The image tag has already been pushed successfully by the application pipeline.

### 4. Load deployment configuration

File: `vars/loadDeploymentConfig.groovy`

Usage:

```groovy
def deploymentConfig = loadDeploymentConfig()
```

The step reads `resources/config/deployment.yaml` with Jenkins' `libraryResource()` function and returns its contents as a String.

Loading this resource does not parse or validate the YAML and does not trigger a deployment. The current deployment function receives its host, image, tag, and directory as arguments from the Jenkinsfile.

## Docker helper class

File: `src/org/company/docker/DockerHelper.groovy`

The helper provides:

- `formatImageName(imageName, imageTag)` — returns `imageName:imageTag`.
- `getLatestImageName(imageName)` — returns `imageName:latest`.

This keeps image-tag formatting separate from the Pipeline orchestration code.

## Configure the library in Jenkins

In **Manage Jenkins → System → Global Pipeline Libraries**, configure the library:

| Setting | Value |
|---|---|
| Name | `jenkins-shared-library-task-managerApp` |
| Default version | `main` |
| Retrieval method | Modern SCM |
| SCM | Git |
| Repository URL | `https://github.com/Ntumnyuy-AWS/jenkins-shared-library.git` |

The name configured in Jenkins must match the name used in the application's Jenkinsfile:

```groovy
@Library('jenkins-shared-library-task-managerApp') _
```

The repository can be read without credentials when public. If it is private, configure an appropriate GitHub credential for library retrieval. Do not use the Docker Hub credential for Git operations.

## How the Task Manager pipeline consumes this library

The application repository imports the library and calls its steps:

```groovy
@Library('jenkins-shared-library-task-managerApp') _

// Build the versioned image and latest tag
buildDockerImage(env.DOCKER_IMAGE, env.IMAGE_TAG)

// Verify SSH access
testEc2Connection('EC2_PUBLIC_IP', 'ubuntu', 'aws-ec2-ssh')

// Deploy the versioned image
deployToEc2(
    'EC2_PUBLIC_IP',
    'ubuntu',
    'aws-ec2-ssh',
    env.DOCKER_IMAGE,
    env.IMAGE_TAG,
    '/home/ubuntu/task-manager-deployment'
)
```

The application repository retains project-specific logic such as Maven build and test, artifact verification, Docker Hub authentication, and image publishing. The shared library provides reusable Docker build, SSH test, and EC2 deployment steps.

## Security and operational notes

- Store SSH private keys and Docker Hub tokens in Jenkins Credentials, not in Git.
- Do not commit `.env` files, database passwords, access tokens, or private keys.
- Restrict SSH ingress to trusted source addresses where practical.
- Keep the EC2 host key verification enabled; do not disable strict host-key checking to work around configuration problems.
- Treat Docker daemon access and Jenkins credentials as privileged resources.
- The deployment step updates only the `app` Compose service; it intentionally does not recreate MySQL.
- The image repository and tag must exist in the registry before the deployment step runs.

## Future improvements

- Add automated tests for the Groovy helper and Pipeline steps.
- Add input validation and clearer deployment health checks.
- Parse and validate the YAML resource if it becomes the source of deployment configuration.
- Add rollback support using a previously deployed image tag.
- Introduce explicit library releases or version tags.
- Add registry authentication handling only where it can be implemented without exposing credentials.

## Related project

Task Manager application and Jenkins pipeline: [Ntumnyuy-AWS/task-manager-jenkins](https://github.com/Ntumnyuy-AWS/task-manager-jenkins)
