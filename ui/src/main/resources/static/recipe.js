// Where the API is: set by config.js (from the API_BASE_URL setting), or localhost when running on your computer.
const API_BASE = window.COOKBOOK_API_BASE || "http://localhost:8080";
const API = `${API_BASE}/api/recipes`;
const ACCOUNT_API = `${API_BASE}/api/auth`;
const TYPE_API = `${API_BASE}/api/types`;

console.log("recipe.js loaded");

// Save button 

function token() {
  return sessionStorage.getItem("token");
}

function authedFetch(url, method = "GET", body) {
  const headers = { Authorization: "Bearer " + token() };
  const options = { method: method, headers: headers };
  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }
  return fetch(url, options);
}


async function isSaved(recipeId) {
  const response = await authedFetch(`${ACCOUNT_API}/favorites`);
  if (response.status === 401) return null;
  if (!response.ok) throw new Error(`Request failed: ${response.status}`);
  const saved = await response.json();
  return saved.some(r => r.id === recipeId);
}


async function addSaveButton(card, recipeId) {
  if (!token()) return;

  let saved;
  try {
    saved = await isSaved(recipeId);
  } catch (err) {
    console.error(err);
    return;                      
  }
  if (saved === null) return;    

  const button = document.createElement("button");
  button.type = "button";

  const message = document.createElement("span");
  message.className = "meta";

  const bar = document.createElement("div");
  bar.className = "actions";
  bar.append(button, message);

  function showLabel() {
    button.textContent = saved ? "Saved \u2713 (click to remove)" : "Save recipe";
  }
  showLabel();

  button.addEventListener("click", async () => {
    button.disabled = true;
    message.textContent = "";
    try {
      const method = saved ? "DELETE" : "PUT";
      const response = await authedFetch(`${ACCOUNT_API}/favorites/${recipeId}`, method);
      if (response.status === 401) {
        message.textContent = "Your login expired. Please log in again.";
      } else if (!response.ok) {
        throw new Error(`Request failed: ${response.status}`);
      } else {
        saved = !saved;             // it worked: flip the button
        showLabel();
      }
    } catch (err) {
      console.error(err);
      message.textContent = "Couldn't update your saved recipes right now.";
    } finally {
      button.disabled = false;
    }
  });

  card.querySelector("h2").after(bar);
}

// Edit / delete buttons (only for the recipe's creator, or an admin)

async function whoAmI() {
  if (!token()) return null;
  try {
    const response = await authedFetch(`${ACCOUNT_API}/me`);
    if (!response.ok) return null;
    return await response.json();          // {id, username, role}
  } catch (err) {
    console.error(err);
    return null;
  }
}

function errorText(status, verb) {
  if (status === 401) return "Your login expired. Please log in again.";
  if (status === 403) return "You can only change recipes you created.";
  if (status === 404) return "That recipe no longer exists.";
  return `Couldn't ${verb} the recipe (status ${status}).`;
}

async function addOwnerButtons(card, recipe) {
  const me = await whoAmI();
  if (!me) return;                                       // logged out: no buttons
  const canChange = me.role === "ADMIN" || me.id === recipe.postedById;
  if (!canChange) return;                                // not yours: no buttons (the API refuses too)

  const editButton = document.createElement("button");
  editButton.type = "button";
  editButton.textContent = "Edit recipe";

  const deleteButton = document.createElement("button");
  deleteButton.type = "button";
  deleteButton.className = "danger";
  deleteButton.textContent = "Delete recipe";

  const message = document.createElement("span");
  message.className = "meta";

  const bar = document.createElement("div");
  bar.className = "actions";
  bar.append(editButton, deleteButton, message);
  card.append(bar);

  deleteButton.addEventListener("click", async () => {
    if (!confirm(`Delete "${recipe.title}"? This can't be undone.`)) return;
    deleteButton.disabled = true;
    message.textContent = "";
    try {
      const response = await authedFetch(`${API}/${recipe.id}`, "DELETE");
      if (response.ok) {
        window.location.href = "index.html";             // it's gone, so go back to the list
        return;
      }
      message.textContent = errorText(response.status, "delete");
    } catch (err) {
      console.error(err);
      message.textContent = "Couldn't reach the server. Please try again.";
    }
    deleteButton.disabled = false;
  });

  editButton.addEventListener("click", async () => {
    bar.hidden = true;
    const form = await buildEditForm(recipe, () => { bar.hidden = false; });
    card.append(form);
  });
}

function labelled(text, field) {
  const label = document.createElement("label");
  label.textContent = text;
  label.append(field);
  return label;
}

async function buildEditForm(recipe, onCancel) {
  const form = document.createElement("form");
  form.className = "edit-form";

  const title = document.createElement("input");
  title.required = true;
  title.value = recipe.title;

  const type = document.createElement("select");
  try {
    const response = await fetch(TYPE_API);
    if (!response.ok) throw new Error(`Request failed: ${response.status}`);
    for (const t of await response.json()) {             // [{type: "Dinner"}, ...]
      const option = document.createElement("option");
      option.value = t.type;
      option.textContent = t.type;
      option.selected = t.type.toUpperCase() === recipe.recipeType;   // recipe has "DINNER"
      type.append(option);
    }
  } catch (err) {
    console.error(err);
  }

  const ingredients = document.createElement("textarea");
  ingredients.rows = 6;
  ingredients.value = (recipe.ingredients ?? []).join("\n");

  const steps = document.createElement("textarea");
  steps.rows = 6;
  steps.value = (recipe.steps ?? []).join("\n");

  const save = document.createElement("button");
  save.type = "submit";
  save.textContent = "Save changes";

  const cancel = document.createElement("button");
  cancel.type = "button";
  cancel.textContent = "Cancel";

  const message = document.createElement("span");
  message.className = "meta";

  const buttons = document.createElement("div");
  buttons.className = "actions";
  buttons.append(save, cancel, message);

  form.append(
    labelled("Recipe name", title),
    labelled("Type", type),
    labelled("Ingredients (one per line)", ingredients),
    labelled("Steps (one per line)", steps),
    buttons
  );

  cancel.addEventListener("click", () => {
    form.remove();
    onCancel();
  });

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const lines = field => field.value.split("\n").map(s => s.trim()).filter(s => s !== "");
    const body = {
      title: title.value.trim(),
      recipeType: type.value,
      postedById: recipe.postedById,                     // the API ignores this and keeps the original creator
      ingredients: lines(ingredients),
      steps: lines(steps)
    };
    if (body.ingredients.length === 0 || body.steps.length === 0) {
      message.textContent = "Please keep at least one ingredient and one step.";
      return;
    }

    save.disabled = true;
    message.textContent = "";
    try {
      const response = await authedFetch(`${API}/${recipe.id}`, "PUT", body);
      if (response.ok) {
        window.location.reload();                        // show the updated recipe
        return;
      }
      message.textContent = errorText(response.status, "save");
    } catch (err) {
      console.error(err);
      message.textContent = "Couldn't reach the server. Please try again.";
    }
    save.disabled = false;
  });

  return form;
}
// Load recipe 

async function loadRecipe() {
  const container = document.getElementById("recipeContainer");
  container.innerHTML = "";

  const id = new URLSearchParams(window.location.search).get("id");
  if (!id) {
    container.textContent = "No recipe id in the URL.";
    return;
  }

  try {
    const response = await fetch(`${API}/${id}`);
    if (response.status === 404) {
      container.textContent = "That recipe doesn't exist.";
      return;
    }
    if (!response.ok) throw new Error(`Request failed: ${response.status}`);

    const recipe = await response.json(); 
    const title = document.getElementById("pageTitle");
    title.textContent = recipe.title;
    const card = buildRecipeCard(recipe);
    container.append(card);
    addSaveButton(card, recipe.id);
    addOwnerButtons(card, recipe);
  } catch (err) {
    console.error(err);
    container.textContent = "Couldn't load that recipe right now.";
  }
}

function buildRecipeCard(recipe) {
  const card = document.createElement("section");
  card.className = "card";

  const title = document.createElement("h2");
  title.textContent = recipe.title;

  const heading = document.createElement("h3");
  heading.textContent = "Ingredients";

  const text = document.createElement("p");
  text.textContent = 'Click the checkboxes to add items to your shopping list.';
  text.id = "ingredient-instructions";

  const list = document.createElement("ul");
  list.className = "ingredients";

  (recipe.ingredients ?? []).forEach((name, i) => {
    const li = document.createElement("li");
    const id = `r${recipe.id}-ing-${i}`;

    const box = document.createElement("input");
    box.type = "checkbox";
    box.id = id;
    box.value = name;
    box.addEventListener("change", onToggle);

    const label = document.createElement("label");
    label.htmlFor = id;
    label.textContent = name;

    li.append(box, label);
    list.append(li);
  });

  const stepsHeading = document.createElement("h3");
  stepsHeading.textContent = "Steps";

  const stepsList = document.createElement("ol");
  stepsList.className = "steps";

  recipe.steps.forEach(step => {
      const li = document.createElement("li");
      li.textContent = step;
      stepsList.append(li);
  });

  card.append(title);
  const source = buildSourceLine(recipe.sourceUrl);
  if (source) card.append(source);
  card.append(heading, text, list, stepsHeading, stepsList);
  return card;
}

// "Source: openstove.org" for recipes the scraper found on the web, linking to the original page.
// This also gives the original site credit, which its license asks for.
// Returns null for recipes added through the app (they have no sourceUrl).
function buildSourceLine(sourceUrl) {
  if (!sourceUrl) return null;

  let url;
  try {
    url = new URL(sourceUrl);
  } catch {
    return null;                                         // not a valid address
  }
  // Only real web links: never turn something like "javascript:..." into a clickable link.
  if (url.protocol !== "https:" && url.protocol !== "http:") return null;

  const line = document.createElement("p");
  line.className = "meta source";

  const link = document.createElement("a");
  link.href = url.href;
  link.textContent = url.hostname.replace(/^www\./, "");
  link.target = "_blank";                                // open the original site in a new tab
  link.rel = "noopener noreferrer";                      // the other site can't control this tab

  line.append("Source: ", link);
  return line;
}

function onToggle(event) {
  const box = event.target;
  const items = document.getElementById("shopping-items");

  if (box.checked) {
    const li = document.createElement("li");
    li.dataset.for = box.id;
    li.textContent = box.value;
    items.append(li);
  } else {
    items.querySelector(`[data-for="${box.id}"]`)?.remove();
  }

  document.getElementById("shopping-list").hidden = items.children.length === 0;
}

loadRecipe();
