<%@ include file="header.jspf" %>
<form class="panel narrow" method="post">
  <h1>Create the provider account</h1>
  <p>This page appears only once. You can add customers after you log in.</p>
  <%= csrf %>
  <label>Name <input name="name" maxlength="100" required></label>
  <label>Email <input type="email" name="email" maxlength="100" required></label>
  <label>Password (8 or more characters) <input type="password" name="password" minlength="8" maxlength="100" required></label>
  <button>Create account</button>
</form>
</main></body></html>
