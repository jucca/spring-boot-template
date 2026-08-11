pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 45, unit: 'MINUTES')
    }

    environment {
        APP_IMAGE = "spring-boot-template"
        IMAGE_TAG = "${env.BUILD_NUMBER}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build') {
            steps {
                sh './mvnw -B clean package'
            }
        }

        stage('Trivy File System Scan') {
            steps {
                sh 'trivy fs --severity CRITICAL,HIGH --exit-code 1 .'
            }
        }

        stage('SonarQube Scan') {
            steps {
                withSonarQubeEnv(installationName: 'SonarQube') {
                    sh './mvnw -B sonar:sonar -Dsonar.projectKey=spring-boot-template -Dsonar.projectName=spring-boot-template'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh 'docker build -t ${APP_IMAGE}:${IMAGE_TAG} .'
            }
        }

        stage('Trivy Image Scan') {
            steps {
                sh 'trivy image --severity CRITICAL,HIGH --exit-code 1 ${APP_IMAGE}:${IMAGE_TAG}'
            }
        }

        stage('Deploy to Nexus') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'nexus-creds',
                        usernameVariable: 'NEXUS_USERNAME',
                        passwordVariable: 'NEXUS_PASSWORD'
                    ),
                    string(credentialsId: 'nexus-base-url', variable: 'NEXUS_BASE_URL')
                ]) {
                    sh '''
                    mkdir -p .ci
                    cat > .ci/settings.xml <<EOF
                    <settings>
                      <servers>
                        <server>
                          <id>nexus-snapshots</id>
                          <username>${NEXUS_USERNAME}</username>
                          <password>${NEXUS_PASSWORD}</password>
                        </server>
                        <server>
                          <id>nexus-releases</id>
                          <username>${NEXUS_USERNAME}</username>
                          <password>${NEXUS_PASSWORD}</password>
                        </server>
                        <server>
                          <id>nexus-public</id>
                          <username>${NEXUS_USERNAME}</username>
                          <password>${NEXUS_PASSWORD}</password>
                        </server>
                      </servers>
                    </settings>
                    EOF
                    ./mvnw -B deploy -DskipTests -Pnexus \
                      -Dnexus.base.url=${NEXUS_BASE_URL} \
                      -s .ci/settings.xml
                    '''
                }
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml,**/target/surefire-reports-unit/*.xml'
            sh 'rm -rf .ci/settings.xml || true'
        }
    }
}
