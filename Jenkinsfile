pipeline {
    agent any

    environment {
        MVN = 'D:\\IntelliJ IDEA 2026.2.3\\plugins\\maven-plugin\\lib\\maven3\\bin\\mvn.cmd'
        DEPLOY_DIR = 'D:\\7 sem\\OS\\jaaa\\untitled'
    }

    parameters {
        choice(name: 'APP_ENV', choices: ['dev', 'test'],
               description: 'Окружение приложения')
    }

    stages {
        stage('Checkout') {
            steps { checkout scm }
        }

        stage('Build') {
            steps { bat '"%MVN%" -B clean compile' }
        }

        stage('Static Analysis') {
            steps { bat '"%MVN%" -B checkstyle:check' }
        }

        stage('Test') {
            steps { bat '"%MVN%" -B test' }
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
                "%MVN%" -B exec:java -Dexec.mainClass=Main "-Dexec.args=--promo-check config/${params.APP_ENV}.properties"
            """
        }
    }
}
        stage('Package') {
            steps {
                bat '"%MVN%" -B package -DskipTests'
                bat 'if not exist "target\\FoodDeliveryLab-1.0-SNAPSHOT.jar" exit /b 1'
                archiveArtifacts artifacts: 'target/FoodDeliveryLab-1.0-SNAPSHOT.jar',
                                 fingerprint: true
            }
        }

        stage('Deploy') {
            steps {
                bat '''
                    @echo off
                    if not exist "target\\FoodDeliveryLab-1.0-SNAPSHOT.jar" (
                        echo ERROR: JAR artifact not found
                        exit /b 1
                    )
                    if not exist "config\\dev.properties" exit /b 1
                    if not exist "config\\test.properties" exit /b 1
                    if not exist "%DEPLOY_DIR%" mkdir "%DEPLOY_DIR%"
                    if not exist "%DEPLOY_DIR%\\config" mkdir "%DEPLOY_DIR%\\config"
                    if not exist "%DEPLOY_DIR%\\backup" mkdir "%DEPLOY_DIR%\\backup"

                    if exist "%DEPLOY_DIR%\\application.jar" (
                        copy /Y "%DEPLOY_DIR%\\application.jar" "%DEPLOY_DIR%\\backup\\previous-application.jar"
                        if errorlevel 1 exit /b 1
                    )

                    copy /Y "target\\FoodDeliveryLab-1.0-SNAPSHOT.jar" "%DEPLOY_DIR%\\application.jar"
                    if errorlevel 1 exit /b 1
                    copy /Y "config\\dev.properties" "%DEPLOY_DIR%\\config\\dev.properties"
                    if errorlevel 1 exit /b 1
                    copy /Y "config\\test.properties" "%DEPLOY_DIR%\\config\\test.properties"
                    if errorlevel 1 exit /b 1

                    if not exist "%DEPLOY_DIR%\\application.jar" exit /b 1
                    if not exist "%DEPLOY_DIR%\\config\\dev.properties" exit /b 1
                    if not exist "%DEPLOY_DIR%\\config\\test.properties" exit /b 1
                    echo Deployment files copied successfully.
                '''
            }
        }

        stage('Run and Verify') {
            steps {
                script {
                    int result = bat(returnStatus: true, script:
                        'java -Dapp.config="%DEPLOY_DIR%\\config\\' +
                        "${params.APP_ENV}" +
                        '.properties" -jar "%DEPLOY_DIR%\\application.jar"')
                    if (result != 0) {
                        echo "Smoke test failed (exit code ${result}); restoring previous JAR."
                        bat '''
                            @echo off
                            if exist "%DEPLOY_DIR%\\backup\\previous-application.jar" (
                                copy /Y "%DEPLOY_DIR%\\backup\\previous-application.jar" "%DEPLOY_DIR%\\application.jar"
                                if errorlevel 1 exit /b 1
                                echo Previous application version restored.
                            ) else (
                                echo Rollback unavailable: no previous application version.
                            )
                        '''
                        error("Deployment verification failed; see application diagnostics.")
                    }
                }
            }
        }
    }

    post {
        success { echo "Deployment completed. Environment: ${params.APP_ENV}" }
        failure { echo 'Pipeline failed. Deployment was not marked successful.' }
    }
}
