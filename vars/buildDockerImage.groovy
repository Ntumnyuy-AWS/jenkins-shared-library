
import org.company.docker.DockerHelper

def call(String imageName, String imageTag) {

    def versionedImage = DockerHelper.formatImageName(
            imageName,
            imageTag
    )

    def latestImage = DockerHelper.getLatestImageName(
            imageName
    )

    echo "Building Docker image: ${versionedImage}"

    sh """
        docker build \
            -t "${versionedImage}" \
            -t "${latestImage}" .
    """

    echo "Docker image built successfully."
}
