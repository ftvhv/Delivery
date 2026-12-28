// // trigger test comment
// pipeline {
//     agent any

//     environment {
//         MAVEN_CMD = 'D:/maven/bin/mvn.cmd'
//         JAVA_HOME = 'C:\\Program Files\\Eclipse Adoptium\\jdk-17.0.20.101-hotspot'
//         PATH = "${env.JAVA_HOME}\\bin;D:\\maven\\bin;${env.PATH}"
//     }
        
//     parameters {
//         string(name: 'DELIVERY_NOTE', defaultValue: 'Standard Delivery', description: 'Комментарий к доставке')
//     }

//     stages {
//         stage('Build') {
//             steps {
//                 bat "echo === Delivery Note: ${params.DELIVERY_NOTE} ==="
//                 bat 'D:\\maven\\bin\\mvn.cmd compile'
//             }
//         }
//         stage('Static Analysis') {
//             steps {
//                 bat 'mvn checkstyle:check'
//             }
//         }
//         stage('Test') {
//             steps {
//                 bat 'D:\\maven\\bin\\mvn.cmd test'
//             }
//         }
//         stage('Package') {
//             steps {
//                 bat 'D:\\maven\\bin\\mvn.cmd package -DskipTests'
//             }
//         }
//     }
// }


pipeline {
    agent any

    environment {
        MAVEN_CMD = 'D:/maven/bin/mvn.cmd'
        JAVA_HOME = 'C:\\Program Files\\Eclipse Adoptium\\jdk-17.0.20.101-hotspot'
        PATH = "${env.JAVA_HOME}\\bin;D:\\maven\\bin;${env.PATH}"
    }
        
    parameters {
        choice(name: 'ENVIRONMENT', choices: ['dev', 'test'], description: 'Выберите окружение для запуска')
        string(name: 'DELIVERY_NOTE', defaultValue: 'Standard Delivery', description: 'Комментарий к доставке')
    }

    stages {
        stage('Build') {
            steps {
                bat "echo === Сборка для окружения: ${params.ENVIRONMENT} ==="
                bat "echo === Комментарий: ${params.DELIVERY_NOTE} ==="
                bat "${MAVEN_CMD} clean compile"
            }
        }
        stage('Static Analysis') {
            steps {
                bat "${MAVEN_CMD} checkstyle:check"
            }
        }
        stage('Test') {
            steps {
                bat "${MAVEN_CMD} test"
            }
        }
        stage('Package') {
            steps {
                bat "${MAVEN_CMD} package -DskipTests"
            }
        }
        stage('Run with Config & Secret') {
            steps {
                // Безопасная передача секрета через Credentials Binding
                withCredentials([string(credentialsId: 'delivery-app-secret', variable: 'SECRET_TOKEN')]) {
                    bat """
                        echo Запуск приложения с конфигурацией: ${params.ENVIRONMENT}
                        set APP_CONFIG=config/${params.ENVIRONMENT}.properties
                        set APP_SECRET_TOKEN=${SECRET_TOKEN}
                        "${JAVA_HOME}\\bin\\java.exe" -jar target/delivery-app.jar
                    """
                }
            }
        }
    }
}





