# Bidding Service

A Spring Boot REST API for managing two types of bidding events: **Sealed Tenders** and **Open Auctions**.

The two event types have opposite rules:
- **Sealed Tender:** Used for procurement (such as purchasing developer laptops). Bidders submit bids without seeing what anyone else bid. A bidder can change their bid before closing, and older bids are saved in history. While the tender is open, only the bidder can see their own bid; everyone else's bids stay hidden. When the tender closes, all bids become visible and the lowest bid wins.
- **Open Auction:** Used for selling items (such as an office projector). Anyone can place bids and everyone can see all bids right away. Each new bid by a bidder must be higher than their own previous bid. When the auction closes, the highest bid wins.
## Technologies Used

- **Java:** 21
- **Spring Boot:** 4.1.1
- **Build tool:** Apache Maven 3.10.0 (via Maven Wrapper mvnw.cmd / mvnw)
- **Database:** MySQL
- **Dependencies:**
    - spring-boot-starter-webmvc
    - spring-boot-starter-data-jpa
    - spring-boot-starter-validation
    - mysql-connector-j
## Database Setup and Prerequisites

### Prerequisites
- JDK 21 installed and added to **PATH**.
- MySQL Server running locally on port 3306.

### Setup Instructions
1. Open MySQL Workbench or your MySQL terminal and create the database:
   CREATE DATABASE bidding_service;
2. The application configuration in **src/main/resources/application.yml** uses **spring.jpa.hibernate.ddl-auto: update**, so all required tables are created automatically on first run.

### Environment Variables
The application needs two environment variables to connect to MySQL: **DB_USERNAME** and **DB_PASSWORD**.

To set them in Windows PowerShell for the current terminal session:
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"

These PowerShell commands set the variables only for the current terminal session. They are not saved permanently.

If you are running the project from IntelliJ IDEA:
1. Open **Run/Debug Configurations**.
2. Select **BiddingServiceApplication**.
3. Under **Environment variables**, add:
   DB_USERNAME=root;DB_PASSWORD=your_mysql_password
## Sample Data

The file **sample-data.sql** in the project root contains its own set of sample records for testing:
- **Sealed Tender:** A procurement event for 500 office chairs (**SEALED_TENDER**), including bids from multiple vendors and one bid-history entry.
- **Open Auction:** An auction for surplus industrial machinery (**OPEN_AUCTION**), including multiple competing bids.

These records are specific to **sample-data.sql**. The laptop procurement and office projector examples in the API documentation below are separate examples used to illustrate API requests and responses.

### How to Run the Script
1. Start the application first so Hibernate creates the tables.
2. Open **sample-data.sql** in MySQL Workbench or run it through the MySQL command line:
   Get-Content sample-data.sql | mysql -u root -p bidding_service

**Important warnings:**
- The script targets the **bidding_service** database.
- It inserts new records without deleting or truncating existing data.
- Run it only once. Running it multiple times will insert duplicate sample records because it generates new auto-increment IDs.
- The script has not been run automatically.
## How to Start the Application

1. Make sure MySQL is running and your database credentials are set.
2. In the project folder, run the Maven wrapper:
   .\mvnw.cmd spring-boot:run
   On first run, the Maven wrapper will download Apache Maven automatically if it is not already cached.
3. The server starts on port 8080 (**http://localhost:8080**).
4. To stop the application, press **Ctrl + C** in the terminal.
## How to Run Tests

Run the tests using the Maven wrapper:
.\mvnw.cmd clean test

### Automated Tests Overview
The automated tests live in **src/test/java**.

The test suite contains 16 tests in total:
- **BiddingServiceApplicationTests:** A Spring Boot context test that checks if the application context loads properly. Because it bootstraps the full Spring application context, it requires a working MySQL connection and configured **DB_USERNAME** and **DB_PASSWORD** environment variables.
- **BiddingTests:** 15 unit tests covering the core business rules using Mockito with mocked repositories (these run without requiring MySQL):
    - **Placing and updating sealed-tender bids:** Verifies that a revised bid updates the existing bid and saves the previous amount and timestamp to **bid_history**.
    - **Sealed bid privacy while open:** Checks that a bidder sees only their own bid, and that non-bidders and the event creator see no bid information.
    - **Open-auction bids and amounts:** Checks that each bid is saved as a separate record, and that a bidder's new bid must be higher than their own previous bid.
    - **Open-auction bid visibility:** Checks that all bids and the current highest bidder are visible while the auction is open.
    - **Closing time checks:** Checks that bids submitted before the closing time are accepted, and bids submitted at or after the closing time are rejected.
    - **Winner selection:** Checks that the lowest bid wins a closed sealed tender, and the highest bid wins a closed open auction. Also checks that a closed event with no bids has no winner.
    - **Tied winning bids:** Checks that when winning bids have the exact same amount, the bid submitted earliest wins. This is tested for both sealed tenders and open auctions.
    - **Creator self-bidding prevention:** Checks that event creators cannot place bids on their own events.

The 15 unit tests mock the repository layer and do not depend on an external database. The separate **BiddingServiceApplicationTests** context test attempts to connect to the configured datasource; it requires a reachable MySQL instance with **DB_USERNAME** and **DB_PASSWORD** set in the environment to pass.
## Caller Identity

The application does not use login or sessions. Instead, it uses the HTTP header **X-User-Id** to identify who is making the request:

In Postman, go to the **Headers** tab and add **X-User-Id** with a user ID number.

During testing:
- User ID **1** was used as the event creator.
- User IDs **2**, **3**, and **4** were used as different bidders.

This header is only a simple way to test multiple users.
## API Endpoints

Base URL: **http://localhost:8080**

The request and response JSON payloads shown below are representative examples using laptop procurement for the sealed tender and an office projector for the open auction. Generated IDs, dates, and timestamps are illustrative examples and may differ when the application runs.

### 1. Create an Event
Creates a new sealed tender or open auction.

- **Method:** **POST**
- **Path:** **/api/events**
- **Headers:**
    - **Content-Type: application/json**
    - **X-User-Id: 1** (creator ID)
- **Representative request body:**

{  
  "title": "Laptop Procurement",  
  "description": "Procurement of developer laptops",  
  "type": "SEALED_TENDER",  
  "closingTime": "2026-11-01T18:00:00"  
}  


  *(For an open auction, use **"type": "OPEN_AUCTION"**)*
- **Expected status:** **201 Created**
- **Representative response body:**

{  
  "id": 1,  
  "title": "Laptop Procurement",  
  "description": "Procurement of developer laptops",  
  "type": "SEALED_TENDER",  
  "creatorId": 1,  
  "closingTime": "2026-11-01T18:00:00",  
  "createdAt": "2026-10-16T09:00:00"  
}  


- **Error responses (**400 Bad Request**):** Blank title or description, closing time not in the future, missing or invalid creator ID.
### 2. View an Event
Returns event details. The returned bids depend on whether the event is open or closed, the event type, and who is asking.

- **Method:** **GET**
- **Path:** **/api/events/{eventId}**
- **Headers:**
    - **X-User-Id: 2** (optional)
- **Expected status:** **200 OK**

**Example 1: Open Sealed Tender viewed by participating bidder (User 2) — representative response:**
Other bids are hidden; only **myBid** is populated.

{  
  "id": 1,  
  "title": "Laptop Procurement",  
  "description": "Procurement of developer laptops",  
  "type": "SEALED_TENDER",  
  "creatorId": 1,  
  "closingTime": "2026-11-01T18:00:00",  
  "closed": false,  
  "bids": [],  
  "myBid": {  
    "bidderId": 2,  
    "amount": 42000,  
    "submittedAt": "2026-10-16T09:15:00"  
  },  
  "bidHistory": [],  
  "currentHighestBidderId": null,  
  "currentHighestAmount": null,  
  "winnerBidderId": null,  
  "winningAmount": null  
}  


**Example 2: Open Sealed Tender viewed by creator (User 1) or non-bidder — representative response:**
No bids are visible.

{  
  "id": 1,  
  "title": "Laptop Procurement",  
  "description": "Procurement of developer laptops",  
  "type": "SEALED_TENDER",  
  "creatorId": 1,  
  "closingTime": "2026-11-01T18:00:00",  
  "closed": false,  
  "bids": [],  
  "myBid": null,  
  "bidHistory": [],  
  "currentHighestBidderId": null,  
  "currentHighestAmount": null,  
  "winnerBidderId": null,  
  "winningAmount": null  
}  


**Example 3: Open Auction while still open (Event 2 - Projector Auction) — representative response:**
All bids and the current highest bidder are visible to everyone.

{  
  "id": 2,  
  "title": "Office Projector Auction",  
  "description": "Surplus office projector auction",  
  "type": "OPEN_AUCTION",  
  "creatorId": 1,  
  "closingTime": "2026-11-05T18:00:00",  
  "closed": false,  
  "bids": [  
    {  
      "bidderId": 2,  
      "amount": 5000,  
      "submittedAt": "2026-10-16T09:10:00"  
    },  
    {  
      "bidderId": 3,  
      "amount": 7500,  
      "submittedAt": "2026-10-16T09:20:00"  
    }  
  ],
  "myBid": null,
  "bidHistory": [],
  "currentHighestBidderId": 3,
  "currentHighestAmount": 7500,
  "winnerBidderId": null,
  "winningAmount": null
}


**Example 4: Closed Sealed Tender — representative response:**
When closed, all bids, previous bid history, and the winner are visible.

{  
  "id": 1,  
  "title": "Laptop Procurement",  
  "description": "Procurement of developer laptops",  
  "type": "SEALED_TENDER",  
  "creatorId": 1,  
  "closingTime": "2026-10-16T10:00:00",  
  "closed": true,  
  "bids": [  
    {  
      "bidderId": 2,  
      "amount": 38000,  
      "submittedAt": "2026-10-16T09:30:00"  
    },  
    {  
      "bidderId": 3,  
      "amount": 39000,  
      "submittedAt": "2026-10-16T09:20:00"  
    }  
  ],
  "myBid": null,
  "bidHistory": [
    {  
      "bidId": 1,  
      "bidderId": 2,  
      "previousAmount": 42000,  
      "previousSubmittedAt": "2026-10-16T09:15:00",  
      "changedAt": "2026-10-16T09:30:00"  
    }  
  ],
  "currentHighestBidderId": null,
  "currentHighestAmount": null,
  "winnerBidderId": 2,
  "winningAmount": 38000
}

### 3. List Events
Returns a paginated list of events ordered by creation date descending.

- **Method:** **GET**
- **Path:** **/api/events**
- **Query parameters:**
    - **status**: Filter by **OPEN** or **CLOSED** (optional; returns all if omitted)
    - **page**: Page number, starting at 0 (default: **0**, must be 0 or higher)
    - **size**: Page size (default: **10**, allowed between **1** and **100**)
- **Expected status:** **200 OK**
- **Example request:** **GET /api/events?status=OPEN&page=0&size=10**
- **Representative response body:**

{  
  "content": [  
    {  
      "id": 2,  
      "title": "Office Projector Auction",  
      "description": "Surplus office projector auction",  
      "type": "OPEN_AUCTION",  
      "creatorId": 1,  
      "closingTime": "2026-11-05T18:00:00",  
      "createdAt": "2026-10-16T09:05:00"  
    },  
    {  
      "id": 1,  
      "title": "Laptop Procurement",  
      "description": "Procurement of developer laptops",  
      "type": "SEALED_TENDER",  
      "creatorId": 1,  
      "closingTime": "2026-11-01T18:00:00",  
      "createdAt": "2026-10-16T09:00:00"  
    }  
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10,
    "sort": {
      "sorted": true,
      "unsorted": false,
      "empty": false
    },
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "totalElements": 2,
  "totalPages": 1,
  "last": true,
  "size": 10,
  "number": 0,
  "numberOfElements": 2,
  "first": true,
  "empty": false
}


### 4. Place or Update a Bid
Places a new bid on an open event or updates an existing sealed-tender bid.

- **Method:** **POST**
- **Path:** **/api/events/{eventId}/bids**
- **Headers:**
    - **Content-Type: application/json**
    - **X-User-Id: 2** (bidder ID)
- **Representative request body:**

{  
  "amount": 38000  
}  


- **Difference by event type:**
    - **Sealed Tender:** Updates the bidder's existing bid. The previous amount and timestamp are moved to bid history.
    - **Open Auction:** Saves a new bid record. The amount must be higher than this bidder's own previous bid on this event.
- **Expected status:** **201 Created**
- **Representative response body:**

{  
  "bidId": 1,  
  "eventId": 1,  
  "bidderId": 2,  
  "amount": 38000,  
  "submittedAt": "2026-10-16T09:30:00"  
}  


- **Error responses (**400 Bad Request**):**
    - Bid amount zero or negative (**"amount: must be greater than or equal to 1"**)
    - Event does not exist (**"Event not found"**)
    - Event already closed (**"Bidding is closed for this event"**)
    - Creator bidding on their own event (**"Event creator cannot bid on their own event"**)
    - Open auction bid not higher than previous (**"Your new bid must exceed your previous bid"**)
### 5. View My Bids
Returns all bids placed by the caller across all events.

- **Method:** **GET**
- **Path:** **/api/bids/my**
- **Headers:**
    - **X-User-Id: 2**
- **Expected status:** **200 OK**
- **Representative response body:**

[
  {  
    "bidId": 1,  
    "eventId": 1,  
    "eventTitle": "Laptop Procurement",  
    "eventType": "SEALED_TENDER",  
    "amount": 38000,  
    "submittedAt": "2026-10-16T09:30:00"  
  },  
  {  
    "bidId": 4,  
    "eventId": 2,  
    "eventTitle": "Office Projector Auction",  
    "eventType": "OPEN_AUCTION",  
    "amount": 5000,  
    "submittedAt": "2026-10-16T09:10:00"  
  }  
]


## Postman Testing Results

These results were observed during manual testing with Postman against a local test database.:

- **Event listing:**
    - **GET /api/events** returned two events in the test database.
    - **GET /api/events?status=OPEN** returned both open events.
    - **GET /api/events?status=CLOSED** returned zero events while both events were open.
    - **GET /api/events?page=0&size=1** returned one item, with **totalElements: 2** and **totalPages: 2**.
- **Sealed tender visibility:**
    - **GET /api/events/1** with **X-User-Id: 2** showed that user's own bid, initially **42000**, without exposing other bids while the tender was open.
    - With **X-User-Id: 3**, the response showed that user's own bid of **39000**, with other bids hidden.
    - With the creator ID, **myBid** was **null** and competitor bids remained hidden.
    - Updating bidder 2's sealed bid to **38000** returned HTTP 201. The previous amount **42000** was preserved in bid history.
- **Open auction visibility and bids:**
    - **GET /api/events/2** initially showed four bids and a current highest bid of **7500** from bidder 3.
    - Posting a bid of **7000** as bidder 4 returned HTTP 201 and added a fifth bid.
    - Submitting **7000** again as bidder 4 returned HTTP 400 because the new bid must exceed that bidder's previous bid.
    - The event response continued to show bidder 3 as the current highest bidder with **7500**.
- **My bids:**
    - **GET /api/bids/my** with **X-User-Id: 2** returned that user's bids across events, including the updated sealed-tender bid of **38000** and open-auction bids of **5000** and **5500**.
- **Validation and closing:**
    - A zero bid amount returned HTTP 400.
    - After both test events were manually closed in the separate test database:
        - The sealed tender showed all bids, bid history, and winner bidder 2 at **38000**.
        - The closed open auction showed all five bids and winner bidder 3 at **7500**.
        - Posting another bid to the closed open auction returned HTTP 400 with the message **"Bidding is closed for this event"**.
- **Event creation:**
    - **POST /api/events** returned HTTP 201 during testing.

These checks were performed manually in Postman on a local test database and are separate from the automated unit tests.
## Bidding Rules

### Sealed Tender
- Each bidder has at most one active bid.
- Submitting another bid updates the existing bid instead of creating a new one.
- Previous bid amounts and timestamps are saved in **bid_history**.
- While open, a bidder sees only their own bid.
- A bidder who has not bid sees no bids.
- The event creator sees no bids while the tender is open.
- When closed, all bids and history become visible, and the lowest bid wins.

### Open Auction
- Every bid is stored as a separate record.
- A bidder's new bid must be higher than their own previous bid on that event.
- All bids and the current highest bidder are visible while open.
- When closed, all bids remain visible and the highest bid wins.
- Bids submitted at or after the closing time are rejected.
## Assumptions

Two business rules i decided to add:

1. **Creator cannot bid on own event:** If an event creator attempts to bid on their own event, the request is rejected with HTTP 400.
2. **Earliest submission breaks ties:** If multiple bids tie for the winning amount the bid with the earliest **submittedAt** timestamp wins.
## Project Structure

The project code is located under **src/main/java/com/skillovilla/bidding_service**:

- **controller:** REST controllers handling HTTP requests and status codes.
- **service:** Core business logic and rules:
    - **AuctionEventService**: Event creation, closing time checks, and pagination.
    - **BidService**: Placing bids, updating sealed bids, checking increasing bids, self-bidding rejection, and closing-time validation.
    - **EventViewService**: Visibility filtering, bid history, and winner selection.
    - **MyBidService**: Fetching bids belonging to a user.
- **repository:** Spring Data JPA repositories.
- **entity:** Database entities.
- **dto:** Request and response record classes.
- **exception:** **GlobalExceptionHandler** returning consistent JSON error messages for validation and bad request errors.
- **config:** **TimeConfig** providing a **Clock** bean for time handling.

