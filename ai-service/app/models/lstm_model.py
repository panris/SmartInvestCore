"""
LSTM Model for Stock Price Prediction
"""
import numpy as np
import torch
import torch.nn as nn
from sklearn.preprocessing import MinMaxScaler
from typing import List, Tuple
import logging

logger = logging.getLogger(__name__)


class LSTMModel(nn.Module):
    """
    LSTM Neural Network for time series prediction
    """
    def __init__(self, input_size=1, hidden_size=50, num_layers=2, output_size=1):
        super(LSTMModel, self).__init__()
        self.hidden_size = hidden_size
        self.num_layers = num_layers

        self.lstm = nn.LSTM(
            input_size=input_size,
            hidden_size=hidden_size,
            num_layers=num_layers,
            batch_first=True,
            dropout=0.2 if num_layers > 1 else 0
        )

        self.fc = nn.Linear(hidden_size, output_size)

    def forward(self, x):
        # Initialize hidden state and cell state
        h0 = torch.zeros(self.num_layers, x.size(0), self.hidden_size).to(x.device)
        c0 = torch.zeros(self.num_layers, x.size(0), self.hidden_size).to(x.device)

        # Forward propagate LSTM
        out, _ = self.lstm(x, (h0, c0))

        # Get output from the last time step
        out = self.fc(out[:, -1, :])
        return out


class LSTMPredictor:
    """
    LSTM-based stock price predictor
    """
    def __init__(self, window_size=60, hidden_size=50, num_layers=2):
        self.window_size = window_size
        self.hidden_size = hidden_size
        self.num_layers = num_layers
        self.scaler = MinMaxScaler(feature_range=(0, 1))
        self.model = None
        self.device = torch.device('cuda' if torch.cuda.is_available() else 'cpu')
        logger.info(f"LSTM Predictor initialized. Using device: {self.device}")

    def prepare_data(self, prices: List[float]) -> Tuple[np.ndarray, np.ndarray]:
        """
        Prepare training data with sliding windows
        """
        prices_array = np.array(prices).reshape(-1, 1)
        scaled_data = self.scaler.fit_transform(prices_array)

        X, y = [], []
        for i in range(self.window_size, len(scaled_data)):
            X.append(scaled_data[i - self.window_size:i, 0])
            y.append(scaled_data[i, 0])

        X = np.array(X)
        y = np.array(y)

        # Reshape X to be 3D [samples, time steps, features]
        X = np.reshape(X, (X.shape[0], X.shape[1], 1))

        return X, y

    def train(self, prices: List[float], epochs=50, batch_size=32, learning_rate=0.001):
        """
        Train the LSTM model
        """
        logger.info(f"Training LSTM model with {len(prices)} data points")

        if len(prices) < self.window_size + 10:
            raise ValueError(f"Insufficient data. Need at least {self.window_size + 10} data points")

        # Prepare data
        X, y = self.prepare_data(prices)

        # Convert to PyTorch tensors
        X_train = torch.FloatTensor(X).to(self.device)
        y_train = torch.FloatTensor(y).to(self.device)

        # Initialize model
        self.model = LSTMModel(
            input_size=1,
            hidden_size=self.hidden_size,
            num_layers=self.num_layers,
            output_size=1
        ).to(self.device)

        # Loss and optimizer
        criterion = nn.MSELoss()
        optimizer = torch.optim.Adam(self.model.parameters(), lr=learning_rate)

        # Training loop
        self.model.train()
        for epoch in range(epochs):
            # Forward pass
            outputs = self.model(X_train)
            loss = criterion(outputs, y_train.unsqueeze(1))

            # Backward and optimize
            optimizer.zero_grad()
            loss.backward()
            optimizer.step()

            if (epoch + 1) % 10 == 0:
                logger.info(f'Epoch [{epoch+1}/{epochs}], Loss: {loss.item():.6f}')

        logger.info("LSTM model training completed")

    def predict(self, prices: List[float], days_ahead=1) -> List[dict]:
        """
        Predict future stock prices
        """
        if self.model is None:
            raise ValueError("Model not trained. Call train() first.")

        logger.info(f"Predicting next {days_ahead} day(s)")

        # Prepare the last window of data
        prices_array = np.array(prices[-self.window_size:]).reshape(-1, 1)
        scaled_data = self.scaler.transform(prices_array)

        predictions = []
        current_sequence = scaled_data.copy()

        self.model.eval()
        with torch.no_grad():
            for _ in range(days_ahead):
                # Reshape for model input
                X_input = torch.FloatTensor(current_sequence).unsqueeze(0).to(self.device)

                # Make prediction
                pred_scaled = self.model(X_input).cpu().numpy()

                # Inverse transform to get actual price
                pred_price = self.scaler.inverse_transform(pred_scaled)[0][0]
                predictions.append(pred_price)

                # Update sequence for next prediction
                current_sequence = np.append(current_sequence[1:], pred_scaled, axis=0)

        return predictions

    def evaluate(self, prices: List[float]) -> dict:
        """
        Evaluate model performance and return metrics
        """
        if self.model is None:
            raise ValueError("Model not trained. Call train() first.")

        X, y_true = self.prepare_data(prices)
        X_test = torch.FloatTensor(X).to(self.device)

        self.model.eval()
        with torch.no_grad():
            y_pred_scaled = self.model(X_test).cpu().numpy()

        # Inverse transform predictions
        y_pred = self.scaler.inverse_transform(y_pred_scaled)
        y_true_unscaled = self.scaler.inverse_transform(y_true.reshape(-1, 1))

        # Calculate metrics
        mse = np.mean((y_true_unscaled - y_pred) ** 2)
        rmse = np.sqrt(mse)
        mae = np.mean(np.abs(y_true_unscaled - y_pred))
        mape = np.mean(np.abs((y_true_unscaled - y_pred) / y_true_unscaled)) * 100

        # Calculate R2 score
        ss_res = np.sum((y_true_unscaled - y_pred) ** 2)
        ss_tot = np.sum((y_true_unscaled - np.mean(y_true_unscaled)) ** 2)
        r2_score = 1 - (ss_res / ss_tot)

        metrics = {
            "rmse": float(rmse),
            "mae": float(mae),
            "mape": float(mape),
            "r2_score": float(r2_score)
        }

        logger.info(f"Model evaluation: RMSE={rmse:.4f}, MAE={mae:.4f}, R2={r2_score:.4f}")
        return metrics
