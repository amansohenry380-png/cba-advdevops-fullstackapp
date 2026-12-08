pipeline { 
    agent any
    
    tools {
        jdk 'jdk17'
        maven 'maven3'
    }

    environment {
        SCANNER_HOME= tool 'sonar-scanner'
    }

    stages {
        // checkout git repo
        stage('Git Checkout') {
            steps {
                git branch: 'main', url: 'https://github.com/amansohenry380-png/cba-advdevops-fullstackapp.git'                      
            }
        }
        // compile to find out if there are synthax base errors
        stage('Compile') {
            steps {
            sh  "mvn compile"
            }
        }
        // validate code quality and catch bugs by executing the project's unit tests
        stage('Test') {
            steps {
                sh "mvn test"
            }
        }

        //Security test scan for dependency and filesystem
        //scan current project dir and output result as table in fs.html
        stage('Trivy FS Scan') {
            steps {
                sh "trivy fs --format table -o fs.html ."
            }
        }
        
        //SonarQube analysis
        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('sonar-server') {
                    sh '''$SCANNER_HOME/bin/sonar-scanner -Dsonar.projectName=CBA-Blogging-App -Dsonar.projectKey=CBA-Blogging-App -Dsonar.java.binaries=target'''
                }
            }
        }
        
        stage('Build') {
            steps {
                sh "mvn package"
            }
        }
        
        stage('Publish Artifacts') {
            steps {
                withMaven(globalMavenSettingsConfig: 'maven-settings', jdk: 'jdk17', maven: 'maven3', traceability: true) {
                    sh "mvn deploy"
                } 
            }
        }
    }       
}
