// Show a new month or day as soon as it is picked
document.querySelectorAll("[data-submit]").forEach((input) => {
  input.addEventListener("change", () => input.value && input.form.submit());
});

// Ask before stopping a customer
document.querySelectorAll("form[data-confirm]").forEach((form) => {
  form.addEventListener("submit", (event) => {
    if (!confirm(form.dataset.confirm)) event.preventDefault();
  });
});

// Filter the customer table while typing
const search = document.getElementById("search");
if (search) {
  search.addEventListener("input", () => {
    const text = search.value.trim().toLowerCase();
    document.querySelectorAll("#customers tbody tr").forEach((row) => {
      row.hidden = !row.cells[0].textContent.toLowerCase().includes(text);
    });
  });
}
