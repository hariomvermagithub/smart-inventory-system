from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from app.forecaster import forecast_demand
import logging

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("stockflow-ai")

app = FastAPI(
    title="StockFlow AI Forecasting Microservice",
    description="Calculates time-series stock demand using scikit-learn models.",
    version="1.0.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

@app.get("/health")
def health_check():
    return {"status": "UP", "service": "stockflow-ai"}

@app.get("/api/predict/{product_id}")
def get_prediction(product_id: str):
    logger.info(f"Received forecasting request for product: {product_id}")
    try:
        data = forecast_demand(product_id)
        return data
    except Exception as e:
        logger.error(f"Failed to generate prediction: {e}")
        raise HTTPException(status_code=500, detail=str(e))
