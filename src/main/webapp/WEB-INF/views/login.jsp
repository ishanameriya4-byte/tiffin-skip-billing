<%@ include file="header.jspf" %>
<form class="panel narrow" method="post">
  <h1>Log in</h1>
  <%= csrf %>
  <label>Email <input type="email" name="email" maxlength="100" required></label>
  <label>Password <input type="password" name="password" maxlength="100" required></label>
  <button>Log in</button>
</form>
</main></body></html>
