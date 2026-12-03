# EmprendePiura Backend (Kotlin + Ktor para AWS)

API REST + WebSockets en **Kotlin + Ktor**, diseñada para reemplazar Supabase usando **Amazon EC2 + Amazon RDS (PostgreSQL) + Amazon S3**.

## Arquitectura (Clean & Feature-Based)

```text
src/main/kotlin/com/unp/emprendepiura/backend/
├── Application.kt              # Punto de entrada mínimo
├── di/AppContainer.kt          # Ensamblado de dependencias
├── core/
│   ├── config/                 # Carga tipada desde application.conf / env vars
│   ├── database/               # Pool HikariCP para RDS + helpers JDBC
│   ├── security/               # PasswordHasher (SHA-256) + JWT
│   ├── storage/                # Interfaz StorageService (S3 real y Local fallback)
│   ├── error/                  # Excepciones de dominio y ErrorResponse JSON
│   └── plugins/                # Serialization, StatusPages, Security, CORS, WS, Routing
└── features/                   # Cada dominio separado en dto / repository / service / routes
    ├── auth/                   # Login, registro, perfil, biometría
    ├── catalog/                # Categorías, tiendas aprobadas, productos con filtros
    ├── store/                  # Solicitud/gestión de emprendimiento y CRUD de productos
    ├── orders/                 # Creación atómica con stock (RPC RDS) y estados
    ├── chat/                   # Conversaciones, mensajes y WebSockets en vivo (/ws/chat/{id})
    ├── admin/                  # Snapshot, aprobación de tiendas, moderación y categorías
    └── media/                  # Subida multipart a S3 (productos, comprobantes, rostros, chat)
```

## Compilar y generar el Fat JAR (listo para EC2)

Desde `backend/` (requiere JDK 21):

```powershell
.\gradlew.bat buildFatJar
```

El archivo ejecutable se genera en `build/libs/emprendepiura-backend-all.jar`.

## Despliegue rápido en EC2 (Ubuntu)

1. Instala Java 21 en tu EC2:
   ```bash
   sudo apt update && sudo apt install -y openjdk-21-jre-headless
   ```
2. Sube el JAR (`scp`) y configura tus variables de entorno basándote en `.env.example`:
   ```bash
   export DB_HOST="tu-rds.xxxxxxxx.us-east-1.rds.amazonaws.com"
   export DB_NAME="postgres"
   export DB_USER="postgres"
   export DB_PASSWORD="tu-password"
   export DB_SSL_MODE="require"
   export JWT_SECRET="clave-secreta-larga-32-chars-minimo"
   export STORAGE_PROVIDER="s3"
   export AWS_REGION="us-east-1"
   export AWS_S3_BUCKET="tu-bucket-s3"

   java -Xmx384m -jar emprendepiura-backend-all.jar
   ```
3. Verifica con `curl http://<IP-PUBLICA-EC2>:8080/health`.
