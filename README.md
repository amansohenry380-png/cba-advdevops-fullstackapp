# Production-Grade CI/CD & AWS EKS Infrastructure

End-to-end automated deployment of a Java (Spring Boot) application on AWS: Jenkins CI/CD, code quality and security scanning, artifact management, Kubernetes on Amazon EKS, custom domain routing, and monitoring.

> **Project context:** CloudBoosta Advanced DevOps Bootcamp capstone, completed as a team project (presented 22 August 2026).
> **My role:** I took part in every stage of the project from start to finish: AWS network and server setup, the Jenkins pipeline, quality and security scanning, artifact management, deployment to Amazon EKS, and monitoring.
>
> **About this repository:** the original team repository is private. The application code here is a minimal Spring Boot service that lets the pipeline build, test and package. The full blogging application (login, home and add-post pages) lived in the team repository.

## Architecture

Developer pushes code to GitHub, a webhook triggers Jenkins, and the pipeline tests, scans, packages and deploys to Amazon EKS behind an Application Load Balancer and Route 53.

<!-- Add your architecture diagram here once saved in docs/images/:
![Architecture](docs/images/architecture.png) -->

| Layer | What it does |
|---|---|
| Continuous Integration | A code push triggers a Jenkins pipeline for automated tests and scans |
| Quality & Security | SonarQube static analysis; Trivy filesystem and image vulnerability scans |
| Artifact Storage | Java JARs published to Nexus; container images pushed to Amazon ECR |
| Deployment | Kubernetes deployment on Amazon EKS across multi-AZ private subnets, with EFS for persistent storage |
| Routing & Monitoring | Route 53 and ALB for traffic; Blackbox Exporter, Prometheus and Grafana for observability |

## Pipeline stages

1. **Source code pull:** Jenkins pulls the latest commits from GitHub via webhook.
2. **Unit tests & build:** Maven compiles the code and runs unit tests.
3. **Security & quality scan:** Trivy file system scan and SonarQube analysis with a quality gate.
4. **Artifact publishing:** compiled JAR uploaded to Nexus.
5. **ECR push:** Docker image built, tagged with the build number and pushed to Amazon ECR.
6. **EKS rollout:** Kubernetes deployment updated with zero-downtime rolling updates.

## Tech stack

| Tool / Service | Role | Port | Runs on |
|---|---|---|---|
| Jenkins | CI/CD orchestration | 8080 | AWS EC2 |
| SonarQube | Static code analysis and quality gate | 9000 | AWS EC2 |
| Nexus | Binary and dependency repository | 8081 | AWS EC2 |
| Trivy | File system and container vulnerability scanner | CLI | Jenkins runner |
| Amazon ECR | Private container registry | HTTPS | AWS managed |
| Amazon EKS | Managed Kubernetes | kubectl / ALB | Private subnets, 2 AZs |
| Blackbox Exporter | Endpoint probing | 9115 | AWS EC2 |
| Prometheus | Metrics database | 9090 | AWS EC2 |
| Grafana | Dashboards | 3000 | AWS EC2 |
| SMTP | Email alerting | 25 / 465 | Jenkins runner |

## AWS network design

- Dedicated VPC `CBA-AdvDevOps-vpc` in `eu-west-2` (CIDR `10.0.0.0/16`) with an Internet Gateway.
- Public subnets for the Application Load Balancer; private subnets across two Availability Zones for EKS worker nodes.
- Amazon EFS for persistent Kubernetes volumes, S3 VPC endpoint, and route tables for controlled connectivity.
- Separate EC2 instances for Jenkins, Nexus and SonarQube to isolate workloads.

## Challenges and fixes

| Problem | Fix |
|---|---|
| VMs could not reach the internet | Corrected outbound security group rules so Jenkins could communicate with SonarQube without timeouts |
| Pipeline failed to publish to Nexus (settings) | Corrected the Maven settings configuration to avoid a credential mismatch |
| Pipeline failed to publish to Nexus (policy) | Set the Nexus repository deployment policy to allow redeploy; updated SonarQube and Nexus IPs in Jenkins and the POM |
| Deployment status unchanged after a new build | Replaced the static `latest` image tag with the build number so Kubernetes detects the new image and redeploys |
| Docker push stage failed | Used a Docker access token instead of a password |
| Prometheus failed to start | Installed the correct package for the target OS (Ubuntu) |

## Repository contents

| Path | Purpose |
|---|---|
| `Jenkinsfile` | Pipeline definition |
| `pom.xml` | Maven build configuration (includes the Nexus deploy target) |
| `src/` | Application source and unit test |

## What I learned

- Building a multi-stage CI/CD pipeline and debugging it stage by stage.
- Designing a multi-AZ AWS network for Kubernetes workloads.
- Shifting security left with Trivy and SonarQube quality gates.
- Why immutable image tags matter for reliable Kubernetes rollouts.
