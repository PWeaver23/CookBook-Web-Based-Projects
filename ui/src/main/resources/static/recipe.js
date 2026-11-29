const API = "http://localhost:8080/api/recipes";
const ACCOUNT_API = "http://localhost:8080/api/auth";

console.log("recipe.js loaded");

// Save button 

function token() {
  return sessionStorage.getItem("token");
}

function authedFetch(url, method = "GET") {
  return fetch(url, { method: method, headers: { Authorization: "Bearer " + token() } });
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

  card.append(title, heading, text, list, stepsHeading, stepsList);
  return card;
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
