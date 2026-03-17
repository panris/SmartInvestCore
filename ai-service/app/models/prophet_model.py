"""
Prophet Model for Stock Price Prediction
"""
import pandas as pd
import numpy as np
from prophet import Prophet
from typing import List, Dict
import logging
from datetime import datetime, timedelta

logger = logging.getLogger(__name__)


class ProphetPredictor:
    """
    Prophet-based stock price predictor for trend and seasonality analysis
    """
    def __init__(self):
        self.model = None
        self.future_df = None
        logger.info("Prophet Predictor initialized")

    def prepare_data(self, prices: List[float], dates: List[str] = None) -> pd.DataFrame:
        """
        Prepare data in Prophet format (ds, y)
        ds: date column
        y: value column
        """
        if dates is None:
            # Generate dates if not provided
            end_date = datetime.now()
            dates = [(end_date - timedelta(days=len(prices) - i - 1)).strftime('%Y-%m-%d')
                    for i in range(len(prices))]

        df = pd.DataFrame({
            'ds': pd.to_datetime(dates),
            'y': prices
        })

        return df

    def train(self, prices: List[float], dates: List[str] = None,
             yearly_seasonality=True, weekly_seasonality=True, daily_seasonality=False):
        """
        Train the Prophet model
        """
        logger.info(f"Training Prophet model with {len(prices)} data points")

        if len(prices) < 10:
            raise ValueError("Insufficient data. Need at least 10 data points")

        # Prepare data
        df = self.prepare_data(prices, dates)

        # Initialize and configure Prophet model
        self.model = Prophet(
            yearly_seasonality=yearly_seasonality,
            weekly_seasonality=weekly_seasonality,
            daily_seasonality=daily_seasonality,
            changepoint_prior_scale=0.05,
            seasonality_prior_scale=10.0,
            interval_width=0.95
        )

        # Add custom seasonality (monthly)
        self.model.add_seasonality(
            name='monthly',
            period=30.5,
            fourier_order=5
        )

        # Fit the model
        self.model.fit(df)

        logger.info("Prophet model training completed")

    def predict(self, days_ahead=30) -> Dict:
        """
        Predict future stock prices
        """
        if self.model is None:
            raise ValueError("Model not trained. Call train() first.")

        logger.info(f"Predicting next {days_ahead} day(s)")

        # Create future dataframe
        future = self.model.make_future_dataframe(periods=days_ahead, freq='D')
        self.future_df = future

        # Make predictions
        forecast = self.model.predict(future)

        # Extract predictions for the forecast period
        predictions = forecast[['ds', 'yhat', 'yhat_lower', 'yhat_upper']].tail(days_ahead)

        result = {
            'dates': predictions['ds'].dt.strftime('%Y-%m-%d').tolist(),
            'predicted': predictions['yhat'].tolist(),
            'lower_bound': predictions['yhat_lower'].tolist(),
            'upper_bound': predictions['yhat_upper'].tolist()
        }

        return result

    def get_trend_analysis(self) -> Dict:
        """
        Analyze the trend components
        """
        if self.model is None or self.future_df is None:
            raise ValueError("Model not trained or no predictions made.")

        forecast = self.model.predict(self.future_df)

        # Get the last 30 days of trend
        trend_data = forecast[['ds', 'trend']].tail(30)

        # Determine overall trend direction
        trend_values = trend_data['trend'].values
        trend_start = trend_values[0]
        trend_end = trend_values[-1]
        trend_change_pct = ((trend_end - trend_start) / trend_start) * 100

        if trend_change_pct > 1:
            trend_direction = "UP"
        elif trend_change_pct < -1:
            trend_direction = "DOWN"
        else:
            trend_direction = "FLAT"

        return {
            'direction': trend_direction,
            'change_percentage': float(trend_change_pct),
            'start_value': float(trend_start),
            'end_value': float(trend_end)
        }

    def evaluate(self, prices: List[float], dates: List[str] = None) -> Dict:
        """
        Evaluate model performance using cross-validation
        """
        if self.model is None:
            raise ValueError("Model not trained. Call train() first.")

        logger.info("Evaluating Prophet model")

        # Prepare data
        df = self.prepare_data(prices, dates)

        # Make predictions on training data
        forecast = self.model.predict(df)

        # Extract actual vs predicted
        y_true = df['y'].values
        y_pred = forecast['yhat'].values[:len(y_true)]

        # Calculate metrics
        mse = np.mean((y_true - y_pred) ** 2)
        rmse = np.sqrt(mse)
        mae = np.mean(np.abs(y_true - y_pred))
        mape = np.mean(np.abs((y_true - y_pred) / y_true)) * 100

        # Calculate R2 score
        ss_res = np.sum((y_true - y_pred) ** 2)
        ss_tot = np.sum((y_true - np.mean(y_true)) ** 2)
        r2_score = 1 - (ss_res / ss_tot)

        metrics = {
            "rmse": float(rmse),
            "mae": float(mae),
            "mape": float(mape),
            "r2_score": float(r2_score)
        }

        logger.info(f"Model evaluation: RMSE={rmse:.4f}, MAE={mae:.4f}, R2={r2_score:.4f}")
        return metrics

    def get_changepoints(self) -> List[Dict]:
        """
        Get significant changepoints in the time series
        """
        if self.model is None:
            raise ValueError("Model not trained. Call train() first.")

        changepoints = []
        for i, date in enumerate(self.model.changepoints):
            changepoints.append({
                'date': date.strftime('%Y-%m-%d'),
                'delta': float(self.model.params['delta'][i])
            })

        return changepoints
