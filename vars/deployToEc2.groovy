
def call(String host, String username, String credentialsId,
         String imageName, String imageTag, String deploymentDirectory) {

    def fullImageName = "${imageName}:${imageTag}"

    echo "Starting deployment of ${fullImageName}"
    echo "Target EC2: ${username}@${host}"

    sshagent(credentials: [credentialsId]) {

        withEnv([
                "REMOTE_HOST=${host}",
                "REMOTE_USER=${username}",
                "IMAGE_NAME=${fullImageName}",
                "DEPLOY_DIR=${deploymentDirectory}"
        ]) {

            sh '''
                set -e

                echo "Connecting to EC2..."

                ssh -o BatchMode=yes \
                    -o StrictHostKeyChecking=yes \
                    -o UserKnownHostsFile=/var/jenkins_home/.ssh/known_hosts \
                    "$REMOTE_USER@$REMOTE_HOST" \
                    "cd '$DEPLOY_DIR' &&
                     sudo env DOCKER_IMAGE='$IMAGE_NAME' docker compose pull app &&
                     sudo env DOCKER_IMAGE='$IMAGE_NAME' docker compose up -d --no-deps app"

                echo "Deployment command completed."
            '''
        }
    }

    echo "Deployment of ${fullImageName} completed."
}
