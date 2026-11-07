from app.main import app, HOST, PORT
import uvicorn

if __name__ == "__main__":
    uvicorn.run("app.main:app", host=HOST, port=PORT, reload=True)
