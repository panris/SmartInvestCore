"""
Prediction API Routes
"""
from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field
from typing import List, Optional
import logging
from datetime import datetime, timedelta

from app.models.lstm_model import LSTMPredictor
from app.models.prophet_model import ProphetPredictor

logger = logging.getLogger(__name__)

router = APIRouter()


# Request/Response Models
class TechnicalIndicatorData(BaseModel):
    ma5: Optional[float] = None
    ma10: Optional[float] = None
    ma20: Optional[float] = None
    rsi: Optional[float] = None
    macd: Optional[float] = None


class PredictionRequest(BaseModel):
    symbol: str = Field(..., description="Stock symbol")
    model_type: str = Field(..., description="Model type: LSTM or PROPHET")
    days: int = Field(default=1, ge=1, le=30, description="Number of days to predict")
    historical_prices: List[float] = Field(..., description="Historical closing prices")
    historical_volumes: Optional[List[int]] = None
    indicators: Optional[List[TechnicalIndicatorData]] = None


class PredictionData(BaseModel):
    date: str
    predicted_open: Optional[float] = None
    predicted_close: float
    predicted_high: Optional[float] = None
    predicted_low: Optional[float] = None


class ModelMetrics(BaseModel):
    rmse: float
    mae: float
    mape: Optional[float] = None
    r2_score: float


class PredictionResponse(BaseModel):
    symbol: str
    model_type: str
    predictions: List[PredictionData]
    metrics: ModelMetrics
    trend: str
    confidence: float


@router.post("/predict/lstm", response_model=PredictionResponse)
async def predict_lstm(request: PredictionRequest):
    """
    Predict stock prices using LSTM model
    """
    try:
        logger.info(f"LSTM prediction request for {request.symbol}")

        if len(request.historical_prices) < 60:
            raise HTTPException(
                status_code=400,
                detail="Insufficient data. Need at least 60 historical prices for LSTM"
            )

        # Initialize predictor
        predictor = LSTMPredictor(window_size=60, hidden_size=50, num_layers=2)

        # Train model
        predictor.train(
            prices=request.historical_prices,
            epochs=50,
            batch_size=32,
            learning_rate=0.001
        )

        # Make predictions
        predictions = predictor.predict(
            prices=request.historical_prices,
            days_ahead=request.days
        )

        # Evaluate model
        metrics = predictor.evaluate(request.historical_prices)

        # Determine trend
        if len(predictions) > 0:
            last_actual = request.historical_prices[-1]
            last_predicted = predictions[-1]
            change_pct = ((last_predicted - last_actual) / last_actual) * 100

            if change_pct > 1:
                trend = "UP"
            elif change_pct < -1:
                trend = "DOWN"
            else:
                trend = "FLAT"
        else:
            trend = "FLAT"

        # Calculate confidence based on R2 score
        confidence = max(0.0, min(1.0, metrics['r2_score']))

        # Format predictions
        start_date = datetime.now() + timedelta(days=1)
        formatted_predictions = []

        for i, pred_price in enumerate(predictions):
            pred_date = (start_date + timedelta(days=i)).strftime('%Y-%m-%d')

            # Estimate high/low based on historical volatility
            volatility = 0.02  # 2% default volatility
            if len(request.historical_prices) > 1:
                returns = [
                    (request.historical_prices[i] - request.historical_prices[i-1]) / request.historical_prices[i-1]
                    for i in range(1, len(request.historical_prices))
                ]
                volatility = abs(sum(returns) / len(returns))

            formatted_predictions.append(PredictionData(
                date=pred_date,
                predicted_open=pred_price * (1 - volatility / 2),
                predicted_close=pred_price,
                predicted_high=pred_price * (1 + volatility),
                predicted_low=pred_price * (1 - volatility)
            ))

        response = PredictionResponse(
            symbol=request.symbol,
            model_type="LSTM",
            predictions=formatted_predictions,
            metrics=ModelMetrics(**metrics),
            trend=trend,
            confidence=confidence
        )

        logger.info(f"LSTM prediction completed for {request.symbol}")
        return response

    except Exception as e:
        logger.error(f"LSTM prediction failed: {str(e)}", exc_info=True)
        raise HTTPException(status_code=500, detail=f"Prediction failed: {str(e)}")


@router.post("/predict/prophet", response_model=PredictionResponse)
async def predict_prophet(request: PredictionRequest):
    """
    Predict stock prices using Prophet model
    """
    try:
        logger.info(f"Prophet prediction request for {request.symbol}")

        if len(request.historical_prices) < 30:
            raise HTTPException(
                status_code=400,
                detail="Insufficient data. Need at least 30 historical prices for Prophet"
            )

        # Generate dates for historical data
        end_date = datetime.now()
        dates = [
            (end_date - timedelta(days=len(request.historical_prices) - i - 1)).strftime('%Y-%m-%d')
            for i in range(len(request.historical_prices))
        ]

        # Initialize predictor
        predictor = ProphetPredictor()

        # Train model
        predictor.train(
            prices=request.historical_prices,
            dates=dates
        )

        # Make predictions
        prediction_result = predictor.predict(days_ahead=request.days)

        # Get trend analysis
        trend_analysis = predictor.get_trend_analysis()

        # Evaluate model
        metrics = predictor.evaluate(request.historical_prices, dates)

        # Calculate confidence based on R2 score
        confidence = max(0.0, min(1.0, metrics['r2_score']))

        # Format predictions
        formatted_predictions = []
        for i, (date, pred_close, lower, upper) in enumerate(zip(
            prediction_result['dates'],
            prediction_result['predicted'],
            prediction_result['lower_bound'],
            prediction_result['upper_bound']
        )):
            formatted_predictions.append(PredictionData(
                date=date,
                predicted_open=(pred_close + lower) / 2,
                predicted_close=pred_close,
                predicted_high=upper,
                predicted_low=lower
            ))

        response = PredictionResponse(
            symbol=request.symbol,
            model_type="PROPHET",
            predictions=formatted_predictions,
            metrics=ModelMetrics(**metrics),
            trend=trend_analysis['direction'],
            confidence=confidence
        )

        logger.info(f"Prophet prediction completed for {request.symbol}")
        return response

    except Exception as e:
        logger.error(f"Prophet prediction failed: {str(e)}", exc_info=True)
        raise HTTPException(status_code=500, detail=f"Prediction failed: {str(e)}")


@router.get("/models/status")
async def get_models_status():
    """
    Get status of available models
    """
    return {
        "models": [
            {
                "name": "LSTM",
                "type": "Deep Learning",
                "description": "Long Short-Term Memory neural network for short-term prediction",
                "min_data_points": 60,
                "max_prediction_days": 30
            },
            {
                "name": "Prophet",
                "type": "Statistical",
                "description": "Facebook Prophet for trend and seasonality analysis",
                "min_data_points": 30,
                "max_prediction_days": 90
            }
        ]
    }
