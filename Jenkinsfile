/*
 * CI/CD pipeline: GitHub -> Jenkins -> Maven -> SonarQube -> Trivy -> Nexus
 *                 -> Docker -> Trivy (image) -> Amazon ECR -> Amazon EKS
 *
 * Search this file for <FILL-IN> and replace each value with your own.
 * The first stage stops the build if any <FILL-IN> is left.
 */
pipeline {
    agent any

    triggers {
        githubPush()   // GitHub webhook starts the pipeline
    }

    tools {
        jdk   'jdk17'     // must match Manage Jenkins -> Tools
        maven 'maven3'
    }

    environment {
        SCANNER_HOME = tool 'sonar-scanner'

        // ---- Fill these in ----
        AWS_REGION     = 'eu-west-2'
        AWS_ACCOUNT_ID = '<FILL-IN: 12-digit AWS account id>'
        ECR_REPO_NAME  = '<FILL-IN: ECR repository name>'
        EKS_CLUSTER    = '<FILL-IN: EKS cluster name>'
        APP_DOMAIN     = '<FILL-IN: your app domain, e.g. app.example.com>'
        // -----------------------

        APP_NAME   = 'cba-blogging-app'          // Kubernetes deployment/container name
        IMAGE_TAG  = "${env.BUILD_NUMBER}"       // unique tag per build (no "latest")
        ECR_URI    = "${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPO_NAME}"
    }

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '15'))
        timeout(time: 45, unit: 'MINUTES')
    }

    stages {

        stage('Validate Config') {
            steps {
                script {
                    def values = [AWS_ACCOUNT_ID, ECR_REPO_NAME, EKS_CLUSTER, APP_DOMAIN]
                    if (values.any { it.contains('<FILL-IN') }) {
                        error 'Edit the Jenkinsfile: replace every <FILL-IN> value first.'
                    }
                }
            }
        }

        stage('Git Checkout') {
            steps {
                git branch: 'main', url: 'https://github.com/amansohenry380-png/cba-advdevops-fullstackapp.git'
            }
        }

        stage('Compile') {
            steps { sh 'mvn compile' }
        }

        stage('Unit Tests') {
            steps { sh 'mvn test' }
            post {
                always {
                    junit testResults: '**/target/surefire-reports/*.xml', allowEmptyResults: true
                }
            }
        }

        stage('Trivy FS Scan') {
            steps {
                sh 'trivy fs --format table -o fs.html .'
                archiveArtifacts artifacts: 'fs.html', allowEmptyArchive: true
            }
        }

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('sonar-server') {
                    sh '''$SCANNER_HOME/bin/sonar-scanner \
                          -Dsonar.projectName=CBA-Blogging-App \
                          -Dsonar.projectKey=CBA-Blogging-App \
                          -Dsonar.java.binaries=target'''
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Build') {
            steps { sh 'mvn package -DskipTests' }
        }

        stage('Publish Artifact to Nexus') {
            steps {
                // If this fails with 401/403, add: globalMavenSettingsConfig: 'maven-settings'
                withMaven(jdk: 'jdk17', maven: 'maven3', traceability: true) {
                    sh 'mvn deploy -DskipTests'
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh 'docker build -t ${ECR_URI}:${IMAGE_TAG} .'
            }
        }

        stage('Trivy Image Scan') {
            steps {
                // Fails the build if a fixable CRITICAL vulnerability is found
                sh '''trivy image --severity CRITICAL --ignore-unfixed --exit-code 1 \
                      --format table -o image-scan.html ${ECR_URI}:${IMAGE_TAG}'''
            }
            post {
                always { archiveArtifacts artifacts: 'image-scan.html', allowEmptyArchive: true }
            }
        }

        stage('Push to ECR') {
            steps {
                // Create this in Jenkins: Credentials -> AWS Credentials, ID = aws-creds
                withCredentials([[$class: 'AmazonWebServicesCredentialsBinding', credentialsId: 'aws-creds']]) {
                    sh '''aws ecr get-login-password --region ${AWS_REGION} \
                          | docker login --username AWS --password-stdin ${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com
                          docker push ${ECR_URI}:${IMAGE_TAG}'''
                }
            }
        }

        stage('Deploy to EKS') {
            steps {
                withCredentials([[$class: 'AmazonWebServicesCredentialsBinding', credentialsId: 'aws-creds']]) {
                    sh '''aws eks update-kubeconfig --name ${EKS_CLUSTER} --region ${AWS_REGION}
                          kubectl apply -f k8s/
                          kubectl set image deployment/${APP_NAME} ${APP_NAME}=${ECR_URI}:${IMAGE_TAG}
                          kubectl rollout status deployment/${APP_NAME} --timeout=180s'''
                }
            }
        }

        stage('Smoke Test') {
            steps {
                sh '''sleep 15
                      curl -sf https://${APP_DOMAIN}/health'''
            }
        }
    }

    post {
        failure {
            echo "Pipeline failed at stage: ${env.STAGE_NAME}"
            withCredentials([[$class: 'AmazonWebServicesCredentialsBinding', credentialsId: 'aws-creds']]) {
                sh 'kubectl rollout undo deployment/${APP_NAME} || true'
            }
        }
        always {
            sh 'docker rmi ${ECR_URI}:${IMAGE_TAG} || true'
            cleanWs()
        }
    }
}
