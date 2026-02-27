🚀 Scalable URL Shortening Service

A production-style URL shortening service built using Spring Boot + MySQL, designed with scalability, performance, and clean architecture principles.

📌 Overview

This project implements a backend service that:

Generates short, unique URLs
-Redirects users to original URLs
-Tracks click counts
-Stores metadata like creation time and IP address
-Uses indexed lookups for O(1) redirection performance
-Built as a scalable backend system similar to Bitly or TinyURL.

🛠 Tech Stack

-Java 17
-Spring Boot 3
-Spring Data JPA (Hibernate)
-MySQL
-Maven
-Embedded Tomcat
-Lombok

🏗 Architecture Overview
Controller → Service → Repository → MySQL

Key Design Decisions:
-short_code is indexed + unique for fast redirection.
-Uses GenerationType.IDENTITY for MySQL auto-increment.
-Click count updated using optimized query strategy.
-Clean separation of concerns (Controller / Service / Repository).

📂 Project Structure
src/
 └── main/
      ├── java/com/urlshortener/
      │      ├── controller/
      │      ├── service/
      │      ├── repository/
      │      └── entity/
      └── resources/
             └── application.properties
⚙️ Setup Instructions
1️⃣ Clone the Repository
git clone https://github.com/tejashree-2004/Scalable-URL-Shortening-Service.git
cd Scalable-URL-Shortening-Service
2️⃣ Configure MySQL

Create database:

CREATE DATABASE url_shortener;
Update application.properties:

spring.datasource.url=jdbc:mysql://localhost:3306/url_shortener
spring.datasource.username=your_username
spring.datasource.password=your_password

spring.jpa.hibernate.ddl-auto=update

3️⃣ Run the Application
mvn clean install
mvn spring-boot:run

Application runs on:

http://localhost:8080
📡 API Endpoints
🔹 Create Short URL

POST /shorten

Request Body:

{
  "originalUrl": "https://google.com"
}

Response:

{
  "shortCode": "aB12cd34"
}
🔹 Redirect

GET /{shortCode}

Example:

http://localhost:8080/aB12cd34

Redirects to original URL.

📊 Database Schema
Table: url_mappings
Column	Type	Description
id	BIGINT	Primary Key (Auto Increment)
short_code	VARCHAR(8)	Unique indexed short code
original_url	VARCHAR(2000)	Original URL
click_count	BIGINT	Number of redirects
created_at	DATETIME	Creation timestamp
last_accessed_at	DATETIME	Last redirect time
creator_ip	VARCHAR(45)	IP address (IPv4/IPv6)
🚀 Scalability Considerations

Indexed short_code for O(1) lookups

-Stateless service layer
-Database-driven ID generation
-Designed to extend with:
-Redis caching
-Rate limiting
-Analytics
-Distributed ID generation

🔮 Future Improvements

-Add Redis caching layer
-Add rate limiting per IP
-Add Swagger documentation
-Add Docker support
-Deploy to cloud (AWS / Azure / GCP)
-Implement distributed short code generation
