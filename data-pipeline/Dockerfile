FROM python:3.12-slim
WORKDIR /srv
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
RUN useradd -r -u 1001 pipeline
USER pipeline
# default command is overridden per service in docker-compose.yml
CMD ["python", "processor.py"]
