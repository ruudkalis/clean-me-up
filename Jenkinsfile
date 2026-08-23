pipeline {
    agent {
        label 'docker'
    }

    options {
        disableConcurrentBuilds()
        timestamps()
    }

    environment {
        IMAGE_NAME = 'clean-me-up-rest'
        IMAGE_TAG = "build-${BUILD_NUMBER}"
    }

    stages {
        stage('Test') {
            agent {
                docker {
                    image 'maven:3.9-eclipse-temurin-17'
                    reuseNode true
                }
            }
            steps {
                sh 'mvn -B verify'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Build image') {
            steps {
                sh 'test -f clean-me-up-rest/target/clean-me-up-rest-0.0.1-SNAPSHOT.jar'
                sh 'docker build --tag "$IMAGE_NAME:$IMAGE_TAG" .'
            }
        }

        stage('Mock deploy') {
            steps {
                sh 'scripts/mock-deploy.sh "$IMAGE_NAME:$IMAGE_TAG"'
            }
        }
    }

    post {
        always {
            deleteDir()
        }
    }
}
