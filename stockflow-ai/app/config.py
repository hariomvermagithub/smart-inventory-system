import os

DATABASE_URL = os.getenv("DATABASE_URL", "postgresql://stockflow_admin:stockflow_secure_password@localhost:5432/stockflow_db")
REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379/0")
RABBITMQ_URL = os.getenv("RABBITMQ_URL", "amqp://stockflow_user:stockflow_password@localhost:5672/")
