<%@ include file="header.jspf" %>
<%
  Set<?> skipped = (Set<?>) request.getAttribute("skipped");
  YearMonth month = (YearMonth) request.getAttribute("month");
  BillingRules.Bill bill = (BillingRules.Bill) request.getAttribute("bill");
  LocalDateTime now = Web.now();
%>
<h1>My meals</h1>
<p>You can skip or bring back a meal until <%= BillingRules.CUT_OFF.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)) %> that day.</p>
<section class="panel">
  <h2>Next 7 days</h2>
  <% for (int i = 0; i < 7; i++) {
       LocalDate date = now.toLocalDate().plusDays(i);
       boolean active = user.isActiveOn(date), off = skipped.contains(date); %>
  <div class="row">
    <span><%= DAY.format(date) %></span>
    <span class="tag <%= !active ? "" : off ? "off" : "on" %>"><%= !active ? "No meal" : off ? "Skipped" : "Meal on" %></span>
    <% if (active && BillingRules.canChange(date, now)) { %>
    <form method="post" action="/meals"><%= csrf %>
      <input type="hidden" name="date" value="<%= date %>">
      <button name="action" value="<%= off ? "undo" : "skip" %>" class="<%= off ? "light" : "" %>"><%= off ? "Bring back" : "Skip" %></button>
    </form>
    <% } else { %><span class="muted"><%= active ? "Closed" : "" %></span><% } %>
  </div>
  <% } %>
</section>
<section class="panel">
  <h2>Bill</h2>
  <form class="inline" method="get" action="/meals"><label>Month <input type="month" name="month" value="<%= month %>" data-submit></label><button class="light">Show</button></form>
  <p class="big">&#8377;<%= bill.amount() %></p>
  <p><%= bill.mealsServed() %> <%= bill.mealsServed() == 1 ? "meal" : "meals" %> served &times; &#8377;<%= user.mealPrice() %>. <%= bill.mealsSkipped() %> skipped.</p>
</section>
</main></body></html>
