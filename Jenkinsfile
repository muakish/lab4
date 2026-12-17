
pipeline {
    agent any

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Окружение приложения'
        )
    }

    stages {
        stage('Build') {
            steps {
                bat '"D:\\IntelliJ IDEA 2026.2.3\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd" compile'
            }
        }

        stage('Static Analysis') {
            steps {
                bat 'mvn checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                bat 'mvn test'
            }
        }

        stage('Package') {
            steps {
                bat 'mvn package -DskipTests'
            }
        }

        stage('Configuration Check') {
            steps {
                bat """
                    mvn exec:java -Dexec.mainClass=Main "-Dexec.args=--check-config config/${params.APP_ENV}.properties"
                """
            }
        }

        stage('Admin Promo Test') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'admin-promo-secret',
                        variable: 'ADMIN_PROMO_SECRET'
                    )
                ]) {
                    bat """
                        mvn exec:java -Dexec.mainClass=Main "-Dexec.args=--promo-check config/${params.APP_ENV}.properties"
                    """
                }
            }
        }
    }
}
