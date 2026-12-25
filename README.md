# Tiffin Skip and Billing System

A web app for a tiffin provider and their customers. Customers skip meals they don't need, the provider sees how many meals to cook, and each monthly bill counts only the meals served.

## Features

**Customers**
- Skip a meal, or bring it back, until 8:00 AM that day
- See meals served, meals skipped and the bill for any month

**Provider**
- See the number of meals to cook for any day
- Add customers with their own price per meal and start date
- See every customer's monthly bill, and stop a customer

## How the bill works

Bill = meals served × price per meal.

A day counts as served if the customer was active, didn't skip it, and the cut-off time has passed. So the bill for the current month grows day by day. A customer added after the cut-off time starts the next day.

## Tech stack

Java 17, Servlets, JSP, JDBC, SQLite, JavaScript, HTML, CSS, Apache Tomcat, JUnit, Maven

## Run it

You need JDK 17 or newer and Maven.

```bash
mvn compile exec:java
```

Open http://localhost:8080. The first page creates the provider account. After you log in, add a customer, then log in as that customer from a private window.

The data is saved in `tiffin.db`. Delete this file to start again.

## Tests

```bash
mvn test
```

The 15 tests cover the billing rules and the running app, including late skips and page access.

## How it is organised

| File | What it does |
|---|---|
| `BillingRules.java` | Cut-off time and monthly bill |
| `MealsServlet.java` | The customer's page |
| `ProviderServlet.java` | The provider's page |
| `AccountServlet.java` | First-time setup, login and logout |
| `SecurityFilter.java` | Checks login, role and form tokens before every page |
| `UserDao.java`, `SkipDao.java` | SQL queries through JDBC |
| `Database.java` | Connects to SQLite and creates the two tables |
| `Passwords.java` | Hashes and checks passwords |
| `WEB-INF/views/*.jsp` | The pages |

## Limitations

- There is one provider, and one meal a day.
- The provider chooses each customer's password, and customers can't change it yet.
- A customer's price can't be changed after they are added.
- The app doesn't take payments or limit login attempts.
