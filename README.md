# 🚀 AiChat: Intelligent Real-Time Messaging Platform

AiChat is a premium, high-performance messaging application that combines real-time communication, AI-powered translations, and interactive gaming into a single, sleek experience.

![Chat Platform](https://img.shields.io/badge/AI--Powered-Gemini-blueviolet?style=for-the-badge&logo=google-gemini)
![Tech Stack](https://img.shields.io/badge/Stack-React_|_Spring_Boot-007ACC?style=for-the-badge)
![UI Design](https://img.shields.io/badge/Design-Glassmorphic-00C853?style=for-the-badge)

---

## ✨ Features

### 🌐 AI & Intelligence
- **One-Click Translation**: Instantly translate messages into English, Hindi, Spanish, French, and more.
- **Draft Assistance**: Translate your messages as you type to communicate in your contact's preferred language.
- **Contextual Suggestions**: Get AI-generated smart replies based on the current conversation.

### 🎮 Social Interaction
- **Tic-Tac-Toe**: Challenge contacts to interactive matches directly from the chat window.
- **Real-Time Invites**: Accept or decline game requests with instant feedback notifications.
- **Premium Game UI**: Modern neon-themed game board with smooth animations.

### 🎨 Design & UX
- **Glassmorphic UI**: Ultra-modern dark theme with frosted-glass effects and fluid CSS transitions.
- **Media Support**: Send and view images and documents seamlessly.
- **Real-Time Status**: Live typing indicators, online status, and delivery notifications.

---

## 🛠️ Tech Stack

### **Backend (Spring Boot)**
- **Language**: Java 17
- **Database**: MySQL 8.x
- **Real-Time**: Spring WebSocket (STOMP)
- **AI**: Google Gemini Pro (Spring AI)
- **Security**: JWT & Spring Security

### **Frontend (React)**
- **Framework**: Vite + React 18
- **Styling**: Vanilla CSS (Premium Glass Design)
- **State/WS**: StompJS & SockJS
- **Icons**: Lucide React

---

## 🚀 Execution Guide

### **1. Prerequisites**
Ensure you have the following installed:
- [Java 17 JDK](https://www.oracle.com/java/technologies/downloads/#java17)
- [Node.js 18+](https://nodejs.org/)
- [MySQL Server 8.x](https://dev.mysql.com/downloads/installer/)
- [Maven](https://maven.apache.org/download.cgi) (optional, but recommended)

### **2. Database Setup**
1. Open your MySQL terminal or Workbench.
2. Run the following command:
   ```sql
   CREATE DATABASE ai_chat_db;
   ```

### **3. Backend Configuration**
1. Navigate to the `backend` directory.
2. Copy `.env.example` to a new file named `.env`:
   ```bash
   cp .env.example .env
   ```
3. Update the `.env` with your credentials:
   - `DB_PASSWORD`: Your MySQL password.
   - `AI_API_KEY`: Your Gemini API key from [Google AI Studio](https://aistudio.google.com/).
   - `JWT_SECRET`: A secure random string for tokens.

### **4. Running the Application**

#### **Step A: Start Backend**
```bash
cd backend
mvn spring-boot:run
```
*The backend will start on `http://localhost:8081`.*

#### **Step B: Start Frontend**
Open a **new terminal** window:
```bash
cd frontend
npm install
npm run dev
```
*The frontend will be available at `http://localhost:5173`.*

---

## 📂 Project Structure
- **/frontend**: React + Vite source code.
- **/backend**: Spring Boot source code and API logic.
- **/docs**: API documentation and Postman collections.
- **/uploads**: Storage for user-shared images and files.

---

## 🧪 Testing the API
Detailed Postman collections for all phases (Auth, Chat, AI, Games) are located in the `backend/` directory:
- `AiChat-Phase1.postman_collection.json` (Auth & Users)
- `AiChat-Phase6.postman_collection.json` (AI & Search)
- ...and more.

---

*Developed with a focus on premium user experience and cutting-edge tech.*
