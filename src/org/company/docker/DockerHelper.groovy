
package org.company.docker

class DockerHelper {

    static String formatImageName(String imageName, String imageTag) {
        return "${imageName}:${imageTag}"
    }

    static String getLatestImageName(String imageName) {
        return "${imageName}:latest"
    }

}
