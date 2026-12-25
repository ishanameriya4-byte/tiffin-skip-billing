<%@ include file="header.jspf" %>
<%
  List<?> rows = (List<?>) request.getAttribute("rows");
  LocalDate date = (LocalDate) request.getAttribute("date");
  YearMonth month = (YearMonth) request.getAttribute("month");
  LocalDate firstDay = BillingRules.firstOpenDay(Web.now());
%>
<h1>Kitchen and bills</h1>
<section class="panel">
  <form class="inline" method="get" action="/provider">
    <label>Day <input type="date" name="date" value="<%= date %>" data-submit></label>
    <label>Bill month <input type="month" name="month" value="<%= month %>" data-submit></label>
    <button class="light">Show</button>
  </form>
  <p class="big"><%= request.getAttribute("meals") %> <%= request.getAttribute("meals").equals(1) ? "meal" : "meals" %> to cook</p>
  <p><%= DAY.format(date) %>. <%= BillingRules.canChange(date, Web.now()) ? "Customers can still change this." : "This count is final." %></p>
</section>
<section class="panel">
  <h2>Customers</h2>
  <% if (rows.isEmpty()) { %><p>No customers yet. Add the first one below.</p><% } else { %>
  <label>Find a customer <input type="search" id="search"></label>
  <div class="scroll"><table id="customers">
    <thead><tr><th>Name</th><th>That day</th><th>Price</th><th>Served</th><th>Skipped</th><th>Bill</th><th></th></tr></thead>
    <tbody>
    <% for (Object item : rows) { ProviderServlet.Row row = (ProviderServlet.Row) item; User c = row.customer(); %>
    <tr>
      <td><%= Web.escape(c.name()) %></td>
      <td><span class="tag <%= !row.active() ? "" : row.skipping() ? "off" : "on" %>"><%= !row.active() ? "No meal" : row.skipping() ? "Skipped" : "Meal on" %></span></td>
      <td>&#8377;<%= c.mealPrice() %></td><td><%= row.bill().mealsServed() %></td><td><%= row.bill().mealsSkipped() %></td>
      <td><strong>&#8377;<%= row.bill().amount() %></strong></td>
      <td><% if (c.endDate() == null) { %><form method="post" action="/provider" data-confirm="Stop meals for this customer after today?"><%= csrf %><input type="hidden" name="id" value="<%= c.id() %>"><button name="action" value="stop" class="light">Stop</button></form><% } else { %><span class="muted">Stopped</span><% } %></td>
    </tr>
    <% } %>
    </tbody>
    <tfoot><tr><td colspan="5">Total for the month so far</td><td colspan="2"><strong>&#8377;<%= request.getAttribute("total") %></strong></td></tr></tfoot>
  </table></div>
  <% } %>
</section>
<form class="panel" method="post" action="/provider">
  <h2>Add a customer</h2>
  <%= csrf %>
  <div class="grid">
    <label>Name <input name="name" maxlength="100" required></label>
    <label>Email <input type="email" name="email" maxlength="100" required></label>
    <label>Password for them <input name="password" minlength="8" maxlength="100" autocomplete="off" required></label>
    <label>Price per meal (&#8377;) <input type="number" name="price" min="1" max="1000" required></label>
    <label>First meal <input type="date" name="start" min="<%= firstDay %>" value="<%= firstDay %>" required></label>
  </div>
  <button name="action" value="add">Add customer</button>
</form>
</main></body></html>
