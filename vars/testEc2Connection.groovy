
def call(String host, String username, String credentialsId) {

    echo "Testing SSH connection to ${username}@${host}"

    sshagent(credentials: [credentialsId]) {

        sh """
            ssh -o BatchMode=yes \
                -o StrictHostKeyChecking=yes \
                -o UserKnownHostsFile=/var/jenkins_home/.ssh/known_hosts \
                ${username}@${host} \
                "whoami && hostname"
        """
    }

    echo "EC2 SSH connection successful."
}
