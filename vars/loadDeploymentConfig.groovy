
def call() {

    def deploymentConfig = libraryResource(
            'config/deployment.yaml'
    )

    echo "Deployment configuration loaded successfully."

    echo deploymentConfig

    return deploymentConfig
}
