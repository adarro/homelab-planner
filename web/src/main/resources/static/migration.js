(() => {
  const state = { plans: [], plan: null, toastTimer: null, saveQueue: Promise.resolve(), pendingSaves: new Map() };
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const elements = {
    view: $("#view-migration"),
    planSelect: $("#migration-plan-select"),
    status: $("#migration-plan-status"),
    empty: $("#migration-empty"),
    workspace: $("#migration-workspace"),
    name: $("#migration-plan-name"),
    description: $("#migration-plan-description"),
    capturedAt: $("#migration-captured-at"),
    stats: $("#migration-stats"),
    currentCount: $("#current-entity-count"),
    targetCount: $("#target-entity-count"),
    currentList: $("#current-entity-list"),
    targetList: $("#target-entity-list"),
    retirementCount: $("#retirement-count"),
    retirementList: $("#retirement-list"),
    purchaseCount: $("#target-purchase-count"),
    purchaseList: $("#target-purchase-list"),
    readinessTitle: $("#readiness-title"),
    readinessSummary: $("#readiness-summary"),
    readinessIssues: $("#readiness-issues"),
    toggleStatus: $("#toggle-migration-status"),
    refreshCurrent: $("#refresh-current"),
    deletePlan: $("#delete-migration-plan"),
    createPlan: $("#create-migration-plan"),
    planDialog: $("#migration-plan-dialog"),
    planForm: $("#migration-plan-form"),
    targetDialog: $("#target-entity-dialog"),
    targetForm: $("#target-entity-form"),
    targetDialogTitle: $("#target-dialog-title"),
    targetRelationships: $("#target-relationship-options"),
    targetIdentifiers: $("#target-identifiers-container"),
    addTargetIdentifier: $("#add-target-identifier"),
    seedTarget: $("#seed-target"),
    addTarget: $("#add-target-entity"),
    toast: $("#toast")
  };

  function node(tag, className, text) {
    const element = document.createElement(tag);
    if (className) element.className = className;
    if (text !== undefined) element.textContent = text;
    return element;
  }

  function notify(message, error = false) {
    elements.toast.textContent = message;
    elements.toast.classList.toggle("error", error);
    elements.toast.classList.add("visible");
    clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(() => elements.toast.classList.remove("visible"), 3200);
  }

  async function request(path, options = {}) {
    const response = await fetch(path, {
      ...options,
      headers: { "Content-Type": "application/json", ...options.headers }
    });
    if (!response.ok) {
      const body = await response.json().catch(() => ({}));
      throw new Error(body.message || `Request failed (${response.status}).`);
    }
    return response.status === 204 ? null : response.json();
  }

  function planInput(plan, changes = {}) {
    return {
      name: changes.name ?? plan.name,
      description: changes.description ?? plan.description,
      targetEntities: changes.targetEntities ?? plan.targetEntities,
      decisions: changes.decisions ?? plan.decisions,
      status: changes.status ?? plan.status
    };
  }

  async function loadPlans(selectedId = state.plan?.id) {
    try {
      state.plans = await request("/api/migration-plans");
      state.plan = state.plans.find((plan) => plan.id === selectedId) || state.plans[0] || null;
      render();
    } catch (error) {
      notify(`Could not load migration plans: ${error.message}`, true);
    }
  }

  function entityTypeLabel(type) {
    return ({ HARDWARE: "Hardware", SOFTWARE: "Software", SERVICE: "Service", NETWORK: "Network" })[type] || type;
  }

  function networkLabel(entity, plan) {
    if (entity.vlan == null) return "No VLAN";
    const network = plan.find((item) => item.type === "NETWORK" && item.vlan === entity.vlan);
    return network ? `${network.name} · VLAN ${entity.vlan}` : `VLAN ${entity.vlan}`;
  }

  function updatePlan(plan) {
    state.plans = state.plans.map((item) => item.id === plan.id ? plan : item);
    if (state.plan?.id === plan.id) {
      state.plan = plan;
      render();
    }
  }

  function savePlan(changes, successMessage) {
    const planId = state.plan?.id;
    if (!planId) return Promise.resolve(false);
    state.pendingSaves.set(planId, (state.pendingSaves.get(planId) || 0) + 1);
    const save = async () => {
      const plan = state.plans.find((item) => item.id === planId);
      if (!plan) {
        finishSave(planId);
        return false;
      }
      try {
        const planChanges = typeof changes === "function" ? changes(plan) : changes;
        const updatedChanges = plan.status === "READY" && Object.keys(planChanges).some((key) => key !== "status")
          ? { ...planChanges, status: "DRAFT" }
          : planChanges;
        const updated = await request(`/api/migration-plans/${encodeURIComponent(planId)}`, {
          method: "PUT",
          body: JSON.stringify(planInput(plan, updatedChanges))
        });
        state.plans = state.plans.map((item) => item.id === updated.id ? updated : item);
        const remaining = finishSave(planId);
        if (state.plan?.id === planId && remaining === 0) {
          state.plan = updated;
          render();
        }
        if (successMessage) notify(successMessage);
        return true;
      } catch (error) {
        finishSave(planId);
        notify(`Could not save migration plan: ${error.message}`, true);
        await loadPlans(planId);
        return false;
      }
    };
    const pending = state.saveQueue.then(save, save);
    state.saveQueue = pending.then(() => undefined, () => undefined);
    return pending;
  }

  function finishSave(planId) {
    const remaining = (state.pendingSaves.get(planId) || 1) - 1;
    if (remaining > 0) state.pendingSaves.set(planId, remaining);
    else state.pendingSaves.delete(planId);
    return remaining;
  }

  function render() {
    const selectedId = state.plan?.id || "";
    elements.planSelect.replaceChildren();
    if (!state.plans.length) {
      elements.planSelect.append(new Option("No plans yet", ""));
    } else {
      state.plans.forEach((plan) => elements.planSelect.append(new Option(plan.name, plan.id, false, plan.id === selectedId)));
    }
    elements.empty.hidden = Boolean(state.plan);
    elements.workspace.hidden = !state.plan;
    elements.status.textContent = state.plan ? (state.plan.status === "READY" ? "Ready · not yet performed" : "Draft") : "No plan selected";
    elements.status.classList.toggle("ready", state.plan?.status === "READY");
    elements.refreshCurrent.disabled = !state.plan;
    elements.deletePlan.disabled = !state.plan;
    if (!state.plan) return;

    const plan = state.plan;
    elements.name.value = plan.name;
    elements.description.value = plan.description || "";
    elements.capturedAt.textContent = new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(new Date(plan.capturedAt));
    renderStats(plan);
    renderCurrent(plan);
    renderTarget(plan);
    renderRetirements(plan);
    renderPurchases(plan);
    renderReadiness(plan);
  }

  function renderStats(plan) {
    const mappedIds = new Set(plan.decisions.flatMap((decision) => decision.targetEntityIds || []));
    const targetById = new Map(plan.targetEntities.map((entity) => [entity.id, entity]));
    const changed = plan.decisions.filter((decision) => {
      if (decision.disposition === "MOVE") return true;
      const current = plan.currentEntities.find((entity) => entity.id === decision.currentEntityId);
      const target = targetById.get((decision.targetEntityIds || [])[0]);
      return current && target && current.vlan !== target.vlan;
    }).length;
    const values = [
      ["CURRENT", plan.currentEntities.length],
      ["TARGET", plan.targetEntities.length],
      ["MOVED / CHANGED", changed],
      ["REPLACEMENTS", plan.decisions.filter((decision) => decision.disposition === "REPLACE").length],
      ["RETIREMENTS", plan.decisions.filter((decision) => ["REPLACE", "RETIRE"].includes(decision.disposition)).length],
      ["NEW TARGET ITEMS", plan.targetEntities.filter((entity) => !mappedIds.has(entity.id)).length]
    ];
    elements.stats.replaceChildren();
    values.forEach(([label, count]) => {
      const card = node("article", "migration-stat");
      card.append(node("span", "", label), node("b", "", String(count)));
      elements.stats.append(card);
    });
    elements.currentCount.textContent = String(plan.currentEntities.length);
    elements.targetCount.textContent = String(plan.targetEntities.length);
  }

  function renderCurrent(plan) {
    elements.currentList.replaceChildren();
    if (!plan.currentEntities.length) {
      elements.currentList.append(node("p", "muted-empty", "The captured Current inventory is empty."));
      return;
    }
    plan.currentEntities.forEach((entity) => {
      const decision = plan.decisions.find((item) => item.currentEntityId === entity.id) || {
        currentEntityId: entity.id,
        targetEntityIds: []
      };
      const card = node("article", "migration-entity-card");
      const heading = node("div", "migration-entity-heading");
      const identity = node("div");
      identity.append(node("b", "", entity.name), node("small", "", `${entityTypeLabel(entity.type)} · ${entity.role}`));
      heading.append(identity, node("span", "migration-entity-network", networkLabel(entity, plan.currentEntities)));
      card.append(heading);

      const details = [];
      const currentState = ({ NOT_IMPLEMENTED: "Not implemented", IN_USE: "In use", RETIRED: "Retired" })[entity.implementationState || "NOT_IMPLEMENTED"];
      details.push(`Implementation: ${currentState} · ${entity.acquisitionState === "TO_PURCHASE" ? "To purchase" : "Owned"}`);
      (entity.identifiers || []).forEach((identifier) => {
        if (identifier.name) details.push(identifier.port ? `${identifier.name}:${identifier.port}` : identifier.name);
      });
      if (entity.requiredNetworkAccess?.length) details.push(`Access: ${entity.requiredNetworkAccess.join(", ")}`);
      if (entity.linksTo?.length) {
        const links = entity.linksTo.map((id) => plan.currentEntities.find((item) => item.id === id)?.name || `Missing entity (${id})`);
        details.push(`Connected to: ${links.join(", ")}`);
      }
      if (details.length) card.append(node("p", "migration-entity-details", details.join(" · ")));

      const controls = node("div", "migration-decision-controls");
      const dispositionLabel = node("label", "migration-field");
      dispositionLabel.append(node("span", "", "Disposition"));
      const disposition = document.createElement("select");
      disposition.dataset.currentEntityId = entity.id;
      disposition.dataset.decisionField = "disposition";
      [
        ["", "Choose…"],
        ["KEEP", "Keep"],
        ["MOVE", "Move"],
        ["REPLACE", "Replace"],
        ["RETIRE", "Retire"]
      ].forEach(([value, label]) => disposition.append(new Option(label, value, false, (decision.disposition || "") === value)));
      dispositionLabel.append(disposition);
      controls.append(dispositionLabel);

      const mapping = node("fieldset", "migration-mapping");
      mapping.append(node("legend", "", decision.disposition === "REPLACE" ? "Replacement Target entities" : "Target entity"));
      const choices = node("div", "mapping-choices");
      const mapped = new Set(decision.targetEntityIds || []);
      plan.targetEntities.forEach((target) => {
        const label = node("label", "mapping-choice");
        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.value = target.id;
        checkbox.dataset.currentEntityId = entity.id;
        checkbox.dataset.decisionField = "targetEntityIds";
        checkbox.checked = mapped.has(target.id);
        checkbox.disabled = decision.disposition === "RETIRE";
        label.append(checkbox, document.createTextNode(`${target.name} · ${entityTypeLabel(target.type)} · ${networkLabel(target, plan.targetEntities)}`));
        choices.append(label);
      });
      (decision.targetEntityIds || []).filter((id) => !plan.targetEntities.some((target) => target.id === id)).forEach((id) => {
        const label = node("label", "mapping-choice missing-reference");
        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.value = id;
        checkbox.dataset.currentEntityId = entity.id;
        checkbox.dataset.decisionField = "targetEntityIds";
        checkbox.checked = true;
        label.append(checkbox, document.createTextNode(`Missing Target entity (${id})`));
        choices.append(label);
      });
      if (!plan.targetEntities.length && !decision.targetEntityIds?.length) choices.append(node("span", "muted-empty", "Add Target entities to map this item."));
      mapping.append(choices);
      controls.append(mapping);

      if (decision.disposition === "RETIRE" || decision.disposition === "REPLACE") {
        const retirement = node("div", "retirement-fields");
        const notes = document.createElement("textarea");
        notes.maxLength = 500;
        notes.rows = 2;
        notes.placeholder = "Retirement notes";
        notes.value = decision.retirementNotes || "";
        notes.dataset.currentEntityId = entity.id;
        notes.dataset.decisionField = "retirementNotes";
        const date = document.createElement("input");
        date.type = "date";
        date.value = decision.plannedRetirementDate || "";
        date.setAttribute("aria-label", `Planned retirement date for ${entity.name}`);
        date.dataset.currentEntityId = entity.id;
        date.dataset.decisionField = "plannedRetirementDate";
        retirement.append(notes, date);
        controls.append(retirement);
      }
      card.append(controls);
      elements.currentList.append(card);
    });
  }

  function renderTarget(plan) {
    elements.targetList.replaceChildren();
    if (!plan.targetEntities.length) {
      elements.targetList.append(node("p", "muted-empty", "Target is empty. Copy Current or add proposed entities and networks."));
      return;
    }
    plan.targetEntities.forEach((entity) => {
      const card = node("article", "migration-entity-card target-entity-card");
      const heading = node("div", "migration-entity-heading");
      const identity = node("div");
      identity.append(node("b", "", entity.name), node("small", "", `${entityTypeLabel(entity.type)} · ${entity.role}`));
      heading.append(identity, node("span", "migration-entity-network", networkLabel(entity, plan.targetEntities)));
      const actions = node("div", "migration-row-actions");
      const edit = node("button", "icon-button", "✎");
      edit.type = "button";
      edit.setAttribute("aria-label", `Edit target ${entity.name}`);
      edit.addEventListener("click", () => openTargetDialog(entity));
      const remove = node("button", "icon-button danger", "×");
      remove.type = "button";
      remove.setAttribute("aria-label", `Remove target ${entity.name}`);
      remove.addEventListener("click", async () => {
        if (!confirm(`Remove "${entity.name}" from Target? Existing decisions referencing it will be flagged for review.`)) return;
        await savePlan({ targetEntities: plan.targetEntities.filter((item) => item.id !== entity.id) });
      });
      actions.append(edit, remove);
      heading.append(actions);
      card.append(heading);
      if (entity.acquisitionState === "TO_PURCHASE") card.append(node("span", "state-pill to-purchase", "To purchase"));
      const identifiers = (entity.identifiers || []).filter((item) => item.name).map((item) => item.port ? `${item.name}:${item.port}` : item.name);
      const stateLabel = ({ NOT_IMPLEMENTED: "Not implemented", IN_USE: "In use", RETIRED: "Retired" })[entity.implementationState || "NOT_IMPLEMENTED"];
      const acquisitionLabel = entity.acquisitionState === "TO_PURCHASE" ? "To purchase" : "Owned";
      card.append(node("p", "migration-entity-details", `Implementation: ${stateLabel} · ${acquisitionLabel}${identifiers.length ? ` · ${identifiers.join(", ")}` : ""}`));
      if (entity.requiredNetworkAccess?.length) card.append(node("p", "migration-entity-details", `Access: ${entity.requiredNetworkAccess.join(", ")}`));
      if (entity.linksTo?.length) {
        const links = entity.linksTo.map((id) => plan.targetEntities.find((item) => item.id === id)?.name || `Missing entity (${id})`);
        card.append(node("p", "migration-entity-details", `Connected to: ${links.join(", ")}`));
      }
      elements.targetList.append(card);
    });
  }

  function renderRetirements(plan) {
    const decisions = plan.decisions.filter((item) => item.disposition === "RETIRE" || item.disposition === "REPLACE");
    elements.retirementCount.textContent = String(decisions.length);
    elements.retirementList.replaceChildren();
    if (!decisions.length) {
      elements.retirementList.append(node("p", "muted-empty", "No equipment is marked for retirement."));
      return;
    }
    decisions.forEach((decision) => {
      const entity = plan.currentEntities.find((item) => item.id === decision.currentEntityId);
      if (!entity) return;
      const row = node("div", "migration-detail-row");
      const detail = node("div");
      detail.append(node("b", "", entity.name), node("small", "", `${entityTypeLabel(entity.type)} · ${networkLabel(entity, plan.currentEntities)}`));
      detail.append(node("small", "", decision.disposition === "REPLACE" ? "Replace" : "Retire"));
      if (decision.disposition === "REPLACE") {
        const replacements = decision.targetEntityIds.map((id) => plan.targetEntities.find((item) => item.id === id)?.name || `Missing Target entity (${id})`);
        if (replacements.length) detail.append(node("small", "", `Replaced by: ${replacements.join(", ")}`));
      }
      if (decision.plannedRetirementDate) detail.append(node("small", "", `Planned ${decision.plannedRetirementDate}`));
      if (decision.retirementNotes) detail.append(node("small", "", decision.retirementNotes));
      row.append(detail);
      elements.retirementList.append(row);
    });
  }

  function renderPurchases(plan) {
    const purchases = plan.targetEntities.filter((entity) => entity.acquisitionState === "TO_PURCHASE");
    elements.purchaseCount.textContent = String(purchases.length);
    elements.purchaseList.replaceChildren();
    if (!purchases.length) {
      elements.purchaseList.append(node("p", "muted-empty", "No Target items need to be acquired."));
      return;
    }
    purchases.forEach((entity) => {
      const row = node("div", "migration-detail-row");
      const detail = node("div");
      detail.append(node("b", "", entity.name), node("small", "", `${entityTypeLabel(entity.type)} · ${entity.role}`));
      row.append(detail, node("span", "state-pill to-purchase", "To purchase"));
      elements.purchaseList.append(row);
    });
  }

  function renderReadiness(plan) {
    const issues = plan.readinessIssues || [];
    elements.readinessTitle.textContent = plan.status === "READY" ? "Ready" : "Draft plan";
    elements.readinessSummary.textContent = plan.status === "READY"
      ? "This plan is validated, but no network changes have been performed."
      : issues.length ? `${issues.length} item${issues.length === 1 ? "" : "s"} need attention before this plan can be marked Ready.` : "All Current items are accounted for. You can mark this plan Ready.";
    elements.readinessIssues.replaceChildren();
    issues.forEach((issue) => elements.readinessIssues.append(node("li", "", issue)));
    elements.readinessIssues.hidden = !issues.length;
    elements.toggleStatus.textContent = plan.status === "READY" ? "Return to Draft" : "Mark plan Ready";
    elements.toggleStatus.disabled = plan.status !== "READY" && issues.length > 0;
  }

  function openTargetDialog(entity = null) {
    const form = elements.targetForm;
    form.reset();
    form.elements.id.value = entity?.id || "";
    elements.targetDialogTitle.textContent = entity ? "Edit Target entity" : "Add Target entity";
    if (entity) {
      form.elements.name.value = entity.name;
      form.elements.type.value = entity.type;
      form.elements.acquisitionState.value = entity.acquisitionState;
      form.elements.implementationState.value = entity.implementationState || "NOT_IMPLEMENTED";
      form.elements.role.value = entity.role;
      form.elements.vlan.value = entity.vlan ?? "";
      form.elements.subnets.value = (entity.subnets || []).join("\n");
      form.elements.requiredNetworkAccess.value = (entity.requiredNetworkAccess || []).join(", ");
      form.elements.description.value = entity.description || "";
    } else {
      form.elements.type.value = "HARDWARE";
      form.elements.acquisitionState.value = "TO_PURCHASE";
      form.elements.implementationState.value = "NOT_IMPLEMENTED";
    }
    elements.targetIdentifiers.replaceChildren();
    (entity?.identifiers || []).forEach((identifier) => elements.targetIdentifiers.append(renderTargetIdentifierRow(identifier)));
    elements.targetRelationships.replaceChildren();
    const plan = state.plan;
    const targets = plan.targetEntities.filter((item) => item.id !== entity?.id);
    targets.sort((a, b) => a.name.localeCompare(b.name));
    const availableIds = new Set(targets.map((item) => item.id));
    const missingIds = (entity?.linksTo || []).filter((id) => !availableIds.has(id));
    [...targets.map((target) => ({ id: target.id, name: `${target.name} · ${entityTypeLabel(target.type)}` })), ...missingIds.map((id) => ({ id, name: `Missing Target entity (${id})` }))].forEach((item) => {
      const label = node("label", "relationship-choice");
      const checkbox = document.createElement("input");
      checkbox.type = "checkbox";
      checkbox.name = "linksTo";
      checkbox.value = item.id;
      checkbox.checked = entity?.linksTo?.includes(item.id) || false;
      label.append(checkbox, document.createTextNode(item.name));
      elements.targetRelationships.append(label);
    });
    if (!targets.length && !missingIds.length) elements.targetRelationships.append(node("span", "no-relationships", "Add other Target entities first to create links."));
    elements.targetDialog.showModal();
    form.elements.name.focus();
  }

  function renderTargetIdentifierRow(identifier = { id: "IP4_ADDRESS", name: "", port: null }) {
    const row = node("div", "identifier-row target-identifier-row");
    const typeSelect = document.createElement("select");
    typeSelect.className = "identifier-select-type";
    [
      ["IP4_ADDRESS", "IPv4 Address"],
      ["IP6_ADDRESS", "IPv6 Address"],
      ["INTERNAL", "Internal Hostname"],
      ["EXTERNAL", "External Domain"],
      ["MDNS", "mDNS (.local)"],
      ["BLUETOOTH", "Bluetooth / MAC"],
      ["SERIAL_NUMBER", "Serial Number"]
    ].forEach(([value, label]) => typeSelect.append(new Option(label, value, false, identifier.id === value)));
    const nameInput = document.createElement("input");
    nameInput.className = "identifier-input-name";
    nameInput.placeholder = "e.g. 192.168.1.100";
    nameInput.maxLength = 120;
    nameInput.value = identifier.name || "";
    const portInput = document.createElement("input");
    portInput.type = "number";
    portInput.className = "identifier-input-port";
    portInput.min = "1";
    portInput.max = "65535";
    portInput.placeholder = "Port";
    portInput.value = identifier.port ?? "";
    const remove = node("button", "icon-button danger", "×");
    remove.type = "button";
    remove.setAttribute("aria-label", "Remove target identifier");
    remove.addEventListener("click", () => row.remove());
    row.append(typeSelect, nameInput, portInput, remove);
    return row;
  }

  async function handleCurrentChange(event) {
    const field = event.target.dataset.decisionField;
    const currentId = event.target.dataset.currentEntityId;
    if (!field || !currentId || !state.plan) return;
    const value = event.target.value;
    const selectedTargetIds = field === "targetEntityIds"
      ? $$(`[data-current-entity-id="${CSS.escape(currentId)}"][data-decision-field="targetEntityIds"]:checked`, elements.currentList).map((input) => input.value)
      : null;
    await savePlan((plan) => {
      const decisions = plan.decisions.map((item) => ({ ...item, targetEntityIds: [...(item.targetEntityIds || [])] }));
      let decision = decisions.find((item) => item.currentEntityId === currentId);
      if (!decision) {
        decision = { currentEntityId: currentId, targetEntityIds: [] };
        decisions.push(decision);
      }
      if (field === "targetEntityIds") {
        decision.targetEntityIds = selectedTargetIds;
      } else if (field === "retirementNotes") {
        decision.retirementNotes = value;
      } else {
        decision[field] = value || null;
      }

      const changes = { decisions };
      if (field === "disposition" && decision.disposition === "RETIRE") {
        const mappedIds = new Set(decision.targetEntityIds);
        const usedElsewhere = new Set(decisions
          .filter((item) => item.currentEntityId !== currentId)
          .flatMap((item) => item.targetEntityIds || []));
        const removeIds = new Set([...mappedIds].filter((id) => !usedElsewhere.has(id)));
        decision.targetEntityIds = [];
        changes.targetEntities = plan.targetEntities.filter((entity) => !removeIds.has(entity.id));
      }
      return changes;
    });
  }

  async function seedTargetFromCurrent() {
    const plan = state.plan;
    if (!plan) return;
    if (plan.targetEntities.length && !confirm("Replace the Target environment with copies of all Current entities?")) return;
    const ids = new Map(plan.currentEntities.map((entity) => [entity.id, crypto.randomUUID()]));
    const targetEntities = plan.currentEntities.map((entity) => ({
      ...entity,
      id: ids.get(entity.id),
      linksTo: (entity.linksTo || []).map((id) => ids.get(id)).filter(Boolean)
    }));
    const decisions = plan.currentEntities.map((entity) => ({
      currentEntityId: entity.id,
      disposition: "KEEP",
      targetEntityIds: [ids.get(entity.id)],
      retirementNotes: "",
      plannedRetirementDate: null
    }));
    await savePlan({ targetEntities, decisions }, "Target copied from Current.");
  }

  $("#create-migration-plan").addEventListener("click", () => elements.planDialog.showModal());
  $$("[data-create-migration-plan]").forEach((button) => button.addEventListener("click", () => elements.planDialog.showModal()));
  $$(".close-migration-dialog").forEach((button) => button.addEventListener("click", () => elements.planDialog.close()));
  elements.planForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const plan = await request("/api/migration-plans", {
        method: "POST",
        body: JSON.stringify({ name: form.get("name"), description: form.get("description") })
      });
      elements.planDialog.close();
      elements.planForm.reset();
      await loadPlans(plan.id);
      notify("Migration plan created with a Current snapshot.");
    } catch (error) {
      notify(`Could not create migration plan: ${error.message}`, true);
    }
  });

  elements.name.addEventListener("change", () => savePlan({ name: elements.name.value }));
  elements.description.addEventListener("change", () => savePlan({ description: elements.description.value }));
  elements.currentList.addEventListener("change", handleCurrentChange);
  elements.addTarget.addEventListener("click", () => openTargetDialog());
  elements.seedTarget.addEventListener("click", seedTargetFromCurrent);
  elements.addTargetIdentifier.addEventListener("click", () => elements.targetIdentifiers.append(renderTargetIdentifierRow()));
  $$(".close-target-dialog").forEach((button) => button.addEventListener("click", () => elements.targetDialog.close()));
  elements.targetForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const id = form.get("id") || crypto.randomUUID();
    const existing = state.plan.targetEntities.find((entity) => entity.id === id);
    const entity = {
      id,
      name: form.get("name"),
      type: form.get("type"),
      role: form.get("role"),
      acquisitionState: form.get("acquisitionState"),
      implementationState: form.get("implementationState"),
      description: form.get("description"),
      vlan: form.get("vlan") ? Number(form.get("vlan")) : null,
      subnets: form.get("subnets").split(/[\n,]/).map((value) => value.trim()).filter(Boolean),
      requiredNetworkAccess: form.get("requiredNetworkAccess").split(",").map((value) => value.trim()).filter(Boolean),
      linksTo: $$('input[name="linksTo"]:checked', elements.targetForm).map((input) => input.value),
      identifiers: $$(".target-identifier-row", elements.targetForm).map((row) => {
        const name = $(".identifier-input-name", row).value.trim();
        const port = $(".identifier-input-port", row).value.trim();
        return name ? {
          id: $(".identifier-select-type", row).value,
          name,
          port: port ? Number(port) : null
        } : null;
      }).filter(Boolean),
      pricingLinks: existing?.pricingLinks || []
    };
    const targetEntities = existing
      ? state.plan.targetEntities.map((item) => item.id === id ? entity : item)
      : [...state.plan.targetEntities, entity];
    if (await savePlan({ targetEntities }, existing ? "Target entity updated." : "Target entity added.")) {
      elements.targetDialog.close();
    }
  });
  elements.toggleStatus.addEventListener("click", () => {
    const status = state.plan.status === "READY" ? "DRAFT" : "READY";
    savePlan({ status }, status === "READY" ? "Plan marked Ready." : "Plan returned to Draft.");
  });
  elements.refreshCurrent.addEventListener("click", async () => {
    if (!state.plan || !confirm("Re-capture Current from the live inventory? This replaces the saved baseline and resets the plan to Draft.")) return;
    try {
      const plan = await request(`/api/migration-plans/${encodeURIComponent(state.plan.id)}/refresh-current`, { method: "POST" });
      updatePlan(plan);
      notify("Current snapshot re-captured.");
    } catch (error) {
      notify(`Could not re-capture Current: ${error.message}`, true);
    }
  });
  elements.deletePlan.addEventListener("click", async () => {
    if (!state.plan || !confirm(`Delete migration plan "${state.plan.name}"? Inventory entities will not be changed.`)) return;
    try {
      const id = state.plan.id;
      await request(`/api/migration-plans/${encodeURIComponent(id)}`, { method: "DELETE" });
      state.plan = null;
      await loadPlans();
      notify("Migration plan deleted.");
    } catch (error) {
      notify(`Could not delete migration plan: ${error.message}`, true);
    }
  });

  elements.planSelect.addEventListener("change", () => {
    state.plan = state.plans.find((plan) => plan.id === elements.planSelect.value) || null;
    render();
  });
  document.querySelectorAll('[data-view="migration"]').forEach((button) => button.addEventListener("click", () => loadPlans()));
  loadPlans();
})();
