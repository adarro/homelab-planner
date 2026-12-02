const entityTypes = [
  { value: "NETWORK", label: "Network", icon: "⌁" },
  { value: "HARDWARE", label: "Hardware", icon: "▣" },
  { value: "SOFTWARE", label: "Software", icon: "▧" },
  { value: "SERVICE", label: "Service", icon: "◉" }
];
const layerOrder = ["NETWORK", "HARDWARE", "SOFTWARE", "SERVICE"];
const layerNames = { NETWORK: "Network", HARDWARE: "Hardware", SOFTWARE: "Software", SERVICE: "Service" };
const state = {
  entities: [],
  view: "overview",
  toastTimer: null,
  discoveryMethods: [],
  discoveryInterfaces: [],
  discoveryInterfaceIndex: "",
  discoveryRun: null,
  discoveryMessage: "Choose an interface and confirm your scope to begin.",
  discoveryLoading: false,
  discoveryLoaded: false,
  renderedDiscoveryRun: null
};
const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
const entityType = (type) => entityTypes.find((item) => item.value === type) || entityTypes[1];

const elements = {
  toast: $("#toast"),
  pageCrumb: $("#page-crumb"),
  statTotal: $("#stat-total"),
  statOwned: $("#stat-owned"),
  statPurchase: $("#stat-purchase"),
  statVlans: $("#stat-vlans"),
  inventoryCount: $("#inventory-count"),
  topologyCount: $("#topology-count"),
  purchaseList: $("#purchase-list"),
  purchaseCount: $("#purchase-count"),
  miniTopology: $("#mini-topology"),
  overviewSegments: $("#overview-segments"),
  topologyCanvas: $("#topology-canvas"),
  connections: $("#connections"),
  topologyLayers: $("#topology-layers"),
  emptyTopology: $("#empty-topology"),
  inventoryList: $("#inventory-list"),
  searchInput: $("#search-input"),
  typeFilter: $("#type-filter"),
  stateFilter: $("#state-filter"),
  implFilter: $("#impl-filter"),
  resultsCount: $("#results-count"),
  emptyInventory: $("#empty-inventory"),
  networkSummaryCount: $("#network-summary-count"),
  vlanGrid: $("#vlan-grid"),
  accessList: $("#access-list"),
  discoveryInterface: $("#discovery-interface"),
  discoveryInterfaceDetail: $("#discovery-interface-detail"),
  discoveryMethodList: $("#discovery-method-list"),
  discoveryCatalog: $("#discovery-catalog"),
  discoveryScopeConfirmation: $("#discovery-scope-confirmation"),
  startDiscovery: $("#start-discovery"),
  discoveryStatus: $("#discovery-status"),
  discoveryResults: $("#discovery-results"),
  discoveryWarnings: $("#discovery-warnings"),
  discoveryFindings: $("#discovery-findings"),
  applyDiscovery: $("#apply-discovery"),
  entityDialog: $("#entity-dialog"),
  entityForm: $("#entity-form"),
  subnetsField: $("#subnets-field"),
  dialogTitle: $("#dialog-title"),
  dialogEyebrow: $("#dialog-eyebrow"),
  saveButton: $("#save-button"),
  identifiersContainer: $("#identifiers-container"),
  addIdentifierBtn: $("#add-identifier-btn"),
  pricingLinksContainer: $("#pricing-links-container"),
  relationshipOptions: $("#relationship-options"),
  addPricingLinkBtn: $("#add-pricing-link-btn"),
  viewPanels: $$(".view-panel"),
  navLinks: $$(".nav-link"),
  addButtons: $$("[data-add]"),
  viewButtons: $$("[data-view]"),
  goButtons: $$("[data-go]"),
  closeDialogButtons: $$(".close-dialog")
};

function node(tag, className, text) {
  const element = document.createElement(tag);
  if (className) element.className = className;
  if (text !== undefined) element.textContent = text;
  return element;
}

function formatPrice(price) {
  if (price == null || price === "") return null;
  const num = Number(price);
  if (isNaN(num)) return null;
  return `$${num.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

function createPricingBadge(link) {
  const a = node("a", "pricing-badge", "");
  a.href = link.url;
  a.target = "_blank";
  a.rel = "noopener noreferrer";

  const priceFormatted = formatPrice(link.price);
  const title = link.title?.trim();

  if (title && priceFormatted) {
    a.append(node("span", "badge-title", title), node("span", "badge-price", priceFormatted));
    a.title = `${title}: ${priceFormatted} (${link.url})`;
  } else if (title) {
    a.append(node("span", "badge-title", title));
    a.title = `${title} (${link.url})`;
  } else if (priceFormatted) {
    a.append(node("span", "badge-price", priceFormatted));
    a.title = `${priceFormatted} (${link.url})`;
  } else {
    let label = "🔗";
    try {
      label = new URL(link.url).hostname.replace(/^www\./, "");
    } catch (_) {}
    a.append(node("span", "badge-title", label));
    a.title = link.url;
  }

  a.append(node("span", "badge-arrow", "↗"));
  return a;
}

function renderPricingLinkRow(link = { title: "", price: null, url: "" }) {
  const row = node("div", "pricing-link-row");

  const titleInput = document.createElement("input");
  titleInput.type = "text";
  titleInput.className = "pricing-input-title";
  titleInput.placeholder = "Store (e.g. Amazon, NewEgg)";
  titleInput.maxLength = 80;
  titleInput.value = link.title || "";

  const priceInput = document.createElement("input");
  priceInput.type = "number";
  priceInput.step = "0.01";
  priceInput.min = "0";
  priceInput.className = "pricing-input-price";
  priceInput.placeholder = "Price ($)";
  priceInput.value = link.price != null ? link.price : "";

  const urlInput = document.createElement("input");
  urlInput.type = "url";
  urlInput.className = "pricing-input-url";
  urlInput.placeholder = "https://...";
  urlInput.maxLength = 1000;
  urlInput.value = link.url || "";

  const removeBtn = node("button", "icon-button danger", "×");
  removeBtn.type = "button";
  removeBtn.setAttribute("aria-label", "Remove pricing link");
  removeBtn.addEventListener("click", () => row.remove());

  row.append(titleInput, priceInput, urlInput, removeBtn);
  return row;
}

function renderIdentifierRow(identifier = { id: "IP4_ADDRESS", name: "", port: null }) {
  const row = node("div", "identifier-row");

  const typeSelect = document.createElement("select");
  typeSelect.className = "identifier-select-type";
  const idOptions = [
    { value: "IP4_ADDRESS", label: "IPv4 Address" },
    { value: "IP6_ADDRESS", label: "IPv6 Address" },
    { value: "INTERNAL", label: "Internal Hostname" },
    { value: "EXTERNAL", label: "External Domain" },
    { value: "MDNS", label: "mDNS (.local)" },
    { value: "BLUETOOTH", label: "Bluetooth / MAC" },
    { value: "SERIAL_NUMBER", label: "Serial Number" }
  ];
  idOptions.forEach((opt) => {
    const option = document.createElement("option");
    option.value = opt.value;
    option.textContent = opt.label;
    if (identifier.id === opt.value) option.selected = true;
    typeSelect.append(option);
  });

  const nameInput = document.createElement("input");
  nameInput.type = "text";
  nameInput.className = "identifier-input-name";
  nameInput.placeholder = "e.g. 192.168.1.1, host.local";
  nameInput.maxLength = 120;
  nameInput.value = identifier.name || "";

  const portInput = document.createElement("input");
  portInput.type = "number";
  portInput.className = "identifier-input-port";
  portInput.placeholder = "Port";
  portInput.min = "1";
  portInput.max = "65535";
  portInput.value = identifier.port != null ? identifier.port : "";

  const removeBtn = node("button", "icon-button danger", "×");
  removeBtn.type = "button";
  removeBtn.setAttribute("aria-label", "Remove identifier");
  removeBtn.addEventListener("click", () => row.remove());

  row.append(typeSelect, nameInput, portInput, removeBtn);
  return row;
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

function notify(message, error = false) {
  elements.toast.textContent = message;
  elements.toast.classList.toggle("error", error);
  elements.toast.classList.add("visible");
  clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => elements.toast.classList.remove("visible"), 3200);
}

async function refresh() {
  try {
    state.entities = await request("/api/entities");
    render();
  } catch (error) {
    notify(`Could not load your homelab: ${error.message}`, true);
  }
}

function setView(view) {
  state.view = view;
  elements.viewPanels.forEach((panel) => { panel.hidden = panel.id !== `view-${view}`; });
  elements.navLinks.forEach((link) => link.classList.toggle("active", link.dataset.view === view));
  elements.pageCrumb.textContent = ({ overview: "Overview", topology: "Topology", inventory: "Inventory", network: "Network & VLANs", discovery: "Discovery", migration: "Migration Planning" })[view];
  if (view === "topology") requestAnimationFrame(drawConnections);
  if (view === "discovery" && !state.discoveryLoaded) loadDiscovery();
}

function render() {
  elements.statTotal.textContent = String(state.entities.length);
  elements.statOwned.textContent = String(state.entities.filter((item) => item.type === "HARDWARE" && item.acquisitionState === "OWNED").length);
  elements.statPurchase.textContent = String(state.entities.filter((item) => item.acquisitionState === "TO_PURCHASE").length);
  elements.statVlans.textContent = String(new Set(state.entities.filter((item) => item.vlan != null).map((item) => item.vlan)).size);
  elements.inventoryCount.textContent = String(state.entities.length);
  elements.topologyCount.textContent = String(state.entities.filter((item) => item.linksTo.length > 0).length);
  renderOverview();
  renderTopology();
  renderInventory();
  renderNetwork();
  if (state.view === "discovery" && !state.discoveryRun) renderDiscovery();
}

function renderOverview() {
  elements.purchaseList.replaceChildren();
  const purchases = state.entities.filter((item) => item.acquisitionState === "TO_PURCHASE");
  elements.purchaseCount.textContent = String(purchases.length);
  if (!purchases.length) {
    elements.purchaseList.append(node("p", "muted-empty", "Your purchase list is clear."));
  } else {
    purchases.slice(0, 4).forEach((item) => {
      const row = node("div", "purchase-item");
      row.append(node("span", "purchase-icon", entityType(item.type).icon));
      const text = node("div");
      text.append(node("b", "", item.name), node("small", "", item.role));
      row.append(text);
      if (item.pricingLinks?.length) {
        const linksGroup = node("div", "purchase-links-group");
        item.pricingLinks.forEach((link) => {
          linksGroup.append(createPricingBadge(link));
        });
        row.append(linksGroup);
      }
      elements.purchaseList.append(row);
    });
  }

  const byType = new Map(layerOrder.map((type) => [type, state.entities.filter((item) => item.type === type)]));
  elements.miniTopology.replaceChildren();
  layerOrder.forEach((type, index) => {
    const group = node("div", "mini-layer");
    group.append(node("span", "mini-layer-label", layerNames[type]));
    const stack = node("div", "mini-stack");
    (byType.get(type) || []).slice(0, 2).forEach((item) => {
      const icon = node("span", `mini-node ${type.toLowerCase()}`, entityType(type).icon);
      icon.title = item.name;
      stack.append(icon);
    });
    if (!stack.childElementCount) stack.append(node("span", `mini-node ${type.toLowerCase()}`, "·"));
    group.append(stack);
    elements.miniTopology.append(group);
    if (index < layerOrder.length - 1) elements.miniTopology.append(node("span", "mini-arrow", "→"));
  });
  renderSegmentStrip(elements.overviewSegments);
}

function getVlanGroups() {
  const groups = new Map();
  state.entities.forEach((item) => {
    const key = item.vlan == null ? "unassigned" : String(item.vlan);
    if (!groups.has(key)) groups.set(key, []);
    groups.get(key).push(item);
  });
  return [...groups.entries()].sort(([a], [b]) => {
    if (a === "unassigned") return 1;
    if (b === "unassigned") return -1;
    return Number(a) - Number(b);
  });
}

function vlanTitle(entities) {
  const network = entities.find((item) => item.type === "NETWORK");
  return network?.name || entities.find((item) => item.type !== "NETWORK")?.role || "Unassigned";
}

function renderSegmentStrip(container) {
  container.replaceChildren();
  const groups = getVlanGroups().filter(([key]) => key !== "unassigned");
  if (!groups.length) {
    container.append(node("p", "muted-empty", "No VLANs configured yet."));
    return;
  }
  groups.forEach(([vlan, entities]) => {
    const chip = node("div", "segment-chip");
    chip.append(node("span", "segment-glyph", "⌁"));
    const text = node("div");
    text.append(node("b", "", vlanTitle(entities)), node("small", "", `VLAN ${vlan} · ${entities.length} ${entities.length === 1 ? "entity" : "entities"}`));
    chip.append(text);
    container.append(chip);
  });
}

function renderTopology() {
  elements.topologyLayers.replaceChildren();
  elements.emptyTopology.hidden = state.entities.length > 0;
  if (!state.entities.length) {
    elements.connections.replaceChildren();
    return;
  }

  layerOrder.forEach((type) => {
    const items = state.entities.filter((item) => item.type === type);
    if (!items.length) return;
    const layer = node("section", "topology-layer");
    const heading = node("div", "layer-heading");
    const headingText = node("b");
    headingText.append(node("i", type.toLowerCase()), document.createTextNode(layerNames[type]));
    heading.append(headingText);
    const nodes = node("div", "layer-nodes");
    items.forEach((item) => {
      const card = node("button", `entity-node type-${type.toLowerCase()}`);
      card.type = "button";
      card.dataset.entityId = item.id;
      card.setAttribute("aria-label", `Edit ${item.name}`);
      card.append(node("span", "entity-glyph", entityType(type).icon), node("strong", "", item.name), node("small", "", item.role));
      const meta = node("span", "node-meta");
      if (item.vlan != null) meta.append(node("span", "", `VLAN ${item.vlan}`));
      if (item.acquisitionState === "TO_PURCHASE") meta.append(node("span", "purchase-tag", "TO BUY"));
      if (item.identifiers?.length) {
        item.identifiers.forEach((ident) => {
          if (ident.name) {
            const label = ident.port != null ? `${ident.name}:${ident.port}` : ident.name;
            meta.append(node("span", "", label));
          }
        });
      }
      if (meta.childElementCount) card.append(meta);
      card.addEventListener("click", () => openDialog(item));
      nodes.append(card);
    });
    layer.append(heading, nodes);
    elements.topologyLayers.append(layer);
  });
  requestAnimationFrame(drawConnections);
}

function drawConnections() {
  if (state.view !== "topology") return;
  const canvas = elements.topologyCanvas;
  const svg = elements.connections;
  svg.replaceChildren();
  const bounds = canvas.getBoundingClientRect();
  svg.setAttribute("width", String(canvas.clientWidth));
  svg.setAttribute("height", String(canvas.scrollHeight));
  state.entities.forEach((source) => {
    source.linksTo.forEach((targetId) => {
      const sourceNode = $(`[data-entity-id="${CSS.escape(source.id)}"]`, canvas);
      const targetNode = $(`[data-entity-id="${CSS.escape(targetId)}"]`, canvas);
      if (!sourceNode || !targetNode) return;
      const from = sourceNode.getBoundingClientRect();
      const to = targetNode.getBoundingClientRect();
      const x1 = from.left + from.width / 2 - bounds.left + canvas.scrollLeft;
      const y1 = from.top + from.height / 2 - bounds.top + canvas.scrollTop;
      const x2 = to.left + to.width / 2 - bounds.left + canvas.scrollLeft;
      const y2 = to.top + to.height / 2 - bounds.top + canvas.scrollTop;
      const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
      const bend = Math.max(28, Math.abs(y2 - y1) * .45);
      const direction = y2 >= y1 ? 1 : -1;
      path.setAttribute("d", `M ${x1} ${y1} C ${x1} ${y1 + bend * direction}, ${x2} ${y2 - bend * direction}, ${x2} ${y2}`);
      path.setAttribute("class", "connection-path");
      svg.append(path);
    });
  });
}

function renderInventory() {
  const search = elements.searchInput.value.trim().toLowerCase();
  const type = elements.typeFilter.value;
  const acquisition = elements.stateFilter.value;
  const implementation = elements.implFilter ? elements.implFilter.value : "";
  const filtered = state.entities.filter((item) => {
    const identSearch = (item.identifiers || []).map((i) => `${i.id || ""} ${i.name || ""} ${i.port != null ? i.port : ""}`).join(" ");
    const pricingSearch = (item.pricingLinks || []).map((l) => `${l.title || ""} ${l.price != null ? l.price : ""} ${l.url || ""}`).join(" ");
    const searchable = [item.name, item.role, item.description, item.implementationState || "", identSearch, ...(item.requiredNetworkAccess || []), ...(item.subnets || []), pricingSearch].join(" ").toLowerCase();
    return (!search || searchable.includes(search)) &&
           (!type || item.type === type) &&
           (!acquisition || item.acquisitionState === acquisition) &&
           (!implementation || (item.implementationState || "NOT_IMPLEMENTED") === implementation);
  });
  elements.inventoryList.replaceChildren();
  elements.resultsCount.textContent = `${filtered.length} ${filtered.length === 1 ? "item" : "items"}`;
  elements.emptyInventory.hidden = state.entities.length > 0;
  if (state.entities.length && !filtered.length) {
    const noMatches = node("div", "empty-state panel");
    noMatches.append(node("h3", "", "No matching entities"), node("p", "", "Try changing the search or filters."));
    elements.inventoryList.append(noMatches);
  }
  filtered.forEach((item) => {
    const row = node("article", "inventory-row");
    const identity = node("div", "inventory-entity");
    identity.append(node("span", `inventory-glyph type-${item.type.toLowerCase()}`, entityType(item.type).icon));
    const title = node("div");
    title.append(node("b", "", item.name), node("small", "", item.description || item.role));
    identity.append(title);
    const role = rowCell("ROLE", item.role);
    const typeCell = rowCell("TYPE", entityType(item.type).label);
    const network = rowCell("NETWORK", item.vlan == null ? "Not assigned" : `VLAN ${item.vlan}`);
    const stateCell = node("div");
    stateCell.append(node("span", "row-label", "STATE"));
    const stateGroup = node("div", "state-cell-group");
    stateGroup.append(node("span", `state-pill${item.acquisitionState === "TO_PURCHASE" ? " to-purchase" : ""}`, item.acquisitionState === "OWNED" ? "Owned" : "To purchase"));
    const implState = item.implementationState || "NOT_IMPLEMENTED";
    const implLabel = {
      NOT_IMPLEMENTED: "Not implemented",
      IN_USE: "In use",
      RETIRED: "Retired"
    }[implState] || implState;
    const implClass = implState.toLowerCase().replace(/_/g, "-");
    stateGroup.append(node("span", `state-pill ${implClass}`, implLabel));
    stateCell.append(stateGroup);
    const pricingCell = node("div", "pricing-cell");
    if (item.pricingLinks?.length) {
      item.pricingLinks.forEach((link) => {
        pricingCell.append(createPricingBadge(link));
      });
    }
    const actions = node("div", "row-actions");
    const edit = node("button", "icon-button", "✎");
    edit.type = "button";
    edit.setAttribute("aria-label", `Edit ${item.name}`);
    edit.addEventListener("click", () => openDialog(item));
    const remove = node("button", "icon-button danger", "×");
    remove.type = "button";
    remove.setAttribute("aria-label", `Delete ${item.name}`);
    remove.addEventListener("click", () => deleteEntity(item));
    actions.append(edit, remove);
    row.append(identity, role, typeCell, network, stateCell, pricingCell, actions);
    elements.inventoryList.append(row);
  });
}

function rowCell(label, value) {
  const cell = node("div");
  cell.append(node("span", "row-label", label), node("span", "row-value", value));
  return cell;
}

function renderNetwork() {
  const groups = getVlanGroups();
  elements.networkSummaryCount.textContent = String(groups.filter(([key]) => key !== "unassigned").length);
  elements.vlanGrid.replaceChildren();
  if (!groups.length) {
    elements.vlanGrid.append(node("div", "empty-state panel", "No entities added yet."));
  }
  groups.forEach(([vlan, entities]) => {
    const card = node("article", "vlan-card");
    const head = node("div", "vlan-card-head");
    const badge = node("span", "vlan-badge", vlan === "unassigned" ? "—" : vlan);
    const title = node("div", "vlan-title");
    title.append(node("b", "", vlanTitle(entities)), node("small", "", vlan === "unassigned" ? "NO VLAN ASSIGNED" : `802.1Q · VLAN ${vlan}`));
    head.append(badge, title, node("span", "vlan-count", `${entities.length} entities`));
    const members = node("div", "vlan-entities");
    const segmentSubnets = node("div", "segment-subnets");
    entities.filter((item) => item.type === "NETWORK").flatMap((item) => item.subnets || []).forEach((subnet) => {
      segmentSubnets.append(node("span", "segment-subnet", subnet));
    });
    entities.forEach((item) => {
      members.append(node("span", "vlan-entity", item.name));
      if (item.identifiers?.length) {
        item.identifiers.forEach((ident) => {
          if (ident.name) {
            const label = ident.port != null ? `${ident.name}:${ident.port}` : ident.name;
            members.append(node("span", "vlan-entity ip", label));
          }
        });
      }
    });
    card.append(head);
    if (segmentSubnets.childElementCount) card.append(segmentSubnets);
    card.append(members);
    elements.vlanGrid.append(card);
  });

  const access = new Map();
  state.entities.forEach((item) => item.requiredNetworkAccess.forEach((requirement) => {
    if (!access.has(requirement)) access.set(requirement, []);
    access.get(requirement).push(item.name);
  }));
  elements.accessList.replaceChildren();
  if (!access.size) {
    elements.accessList.append(node("p", "muted-empty", "No network access requirements specified."));
  } else {
    [...access.entries()].sort(([a], [b]) => a.localeCompare(b)).forEach(([requirement, names]) => {
      const row = node("div", "access-row");
      row.append(node("b", "", requirement), node("span", "", names.join(", ")));
      elements.accessList.append(row);
    });
  }
}

function toggleSubnetsField() {
  const isNetwork = elements.entityForm.elements.type.value === "NETWORK";
  elements.subnetsField.hidden = !isNetwork;
  elements.entityForm.elements.subnets.required = isNetwork;
}

function interfaceKey(iface) {
  return `${iface.interfaceName}|${iface.address}`;
}

async function loadDiscovery() {
  elements.discoveryStatus.textContent = "Loading discovery methods and local interfaces…";
  try {
    const [methods, interfaces] = await Promise.all([
      request("/api/discovery/methods"),
      request("/api/discovery/interfaces")
    ]);
    state.discoveryMethods = methods;
    state.discoveryInterfaces = interfaces;
    state.discoveryLoaded = true;
    const current = interfaces.findIndex((iface) => interfaceKey(iface) === state.discoveryInterfaceIndex);
    state.discoveryInterfaceIndex = current >= 0 ? interfaceKey(interfaces[current]) : (interfaces[0] ? interfaceKey(interfaces[0]) : "");
    state.discoveryMessage = interfaces.length
      ? "Choose an interface and confirm your scope to begin."
      : "No active local network interfaces are available.";
    renderDiscovery();
  } catch (error) {
    state.discoveryMessage = `Could not load discovery options: ${error.message}`;
    elements.discoveryStatus.textContent = state.discoveryMessage;
    elements.discoveryStatus.classList.add("error");
  }
}

function renderDiscovery() {
  if (!elements.discoveryInterface) return;
  const selected = state.discoveryInterfaces.find((iface) => interfaceKey(iface) === state.discoveryInterfaceIndex);
  const selectedKey = selected ? interfaceKey(selected) : "";
  const reviewPending = Boolean(state.discoveryRun?.findings.length);

  elements.discoveryInterface.replaceChildren();
  if (!state.discoveryInterfaces.length) {
    const option = document.createElement("option");
    option.value = "";
    option.textContent = state.discoveryLoaded ? "No active interfaces found" : "Loading local interfaces…";
    elements.discoveryInterface.append(option);
  } else {
    state.discoveryInterfaces.forEach((iface) => {
      const option = document.createElement("option");
      option.value = interfaceKey(iface);
      const network = iface.networkAssociationStatus === "UNIQUE"
        ? `${iface.networkName} · ${iface.vlan == null ? "VLAN unknown" : `VLAN ${iface.vlan}`}`
        : iface.networkAssociationStatus === "AMBIGUOUS" ? "Ambiguous configured segment" : "No configured segment";
      option.textContent = `${iface.displayName} (${iface.interfaceName}) · ${iface.subnet} · ${network}`;
      option.selected = option.value === selectedKey;
      elements.discoveryInterface.append(option);
    });
  }
  elements.discoveryInterface.value = selectedKey;
  elements.discoveryInterface.disabled = state.discoveryLoading || reviewPending;
  elements.discoveryScopeConfirmation.disabled = state.discoveryLoading || reviewPending;

  elements.discoveryInterfaceDetail.textContent = selected
    ? `${selected.address}/${selected.prefixLength} is observed on ${selected.displayName}. ${selected.networkAssociationStatus === "UNIQUE" ? `Configured segment: ${selected.networkName}; ${selected.vlan == null ? "VLAN ID unknown." : `VLAN ${selected.vlan}.`}` : selected.networkAssociationStatus === "AMBIGUOUS" ? "More than one configured segment matches this subnet; association is unresolved." : "No configured segment matches this subnet; VLAN ID is unknown."} ${selected.supportsMulticast ? "mDNS multicast is available." : "This interface does not report multicast support."}`
    : "Select an active local interface to see its subnet and any configured VLAN association.";

  elements.discoveryMethodList.replaceChildren();
  state.discoveryMethods.filter((method) => method.supported).forEach((method) => {
    const label = node("label", "discovery-method-option");
    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.value = method.id;
    checkbox.checked = method.id === "MDNS";
    checkbox.disabled = state.discoveryLoading || reviewPending;
    const description = node("span");
    description.append(node("b", "", method.name), node("small", "", method.description));
    label.append(checkbox, description);
    elements.discoveryMethodList.append(label);
  });

  elements.discoveryCatalog.replaceChildren();
  state.discoveryMethods.forEach((method) => {
    const card = node("div", `discovery-method-card${method.supported ? "" : " unavailable"}`);
    const description = node("span");
    description.append(
      node("b", "", `${method.name} · ${method.supported ? "Available" : "Not available yet"}`),
      node("small", "", `${method.description} ${method.limitation}`)
    );
    card.append(description);
    elements.discoveryCatalog.append(card);
  });

  elements.startDiscovery.disabled = state.discoveryLoading || reviewPending || !selected || !selected.supportsMulticast ||
    !elements.discoveryScopeConfirmation.checked || !$$("input:checked", elements.discoveryMethodList).length;
  elements.startDiscovery.textContent = state.discoveryLoading ? "Discovering…" : "⌕ Discover on this interface";
  elements.discoveryStatus.textContent = state.discoveryMessage;
  elements.discoveryStatus.classList.toggle("error", state.discoveryMessage.startsWith("Could not"));
  renderDiscoveryResults();
}

function makeVlanSelect(selectedVlan, keepOption = false) {
  const select = document.createElement("select");
  if (keepOption) {
    const keep = document.createElement("option");
    keep.value = "KEEP";
    keep.textContent = "Keep current VLAN";
    select.append(keep);
  } else {
    const unassigned = document.createElement("option");
    unassigned.value = "NONE";
    unassigned.textContent = "No VLAN assignment";
    select.append(unassigned);
  }
  const vlans = new Map();
  state.entities.filter((item) => item.type === "NETWORK" && item.vlan != null).forEach((item) => {
    if (!vlans.has(item.vlan)) vlans.set(item.vlan, item.name);
  });
  [...vlans.entries()].sort(([a], [b]) => a - b).forEach(([vlan, name]) => {
    const option = document.createElement("option");
    option.value = String(vlan);
    option.textContent = `VLAN ${vlan} · ${name}`;
    option.selected = selectedVlan === vlan;
    select.append(option);
  });
  if (selectedVlan != null) select.value = String(selectedVlan);
  return select;
}

function renderDiscoveryResults() {
  const run = state.discoveryRun;
  elements.discoveryResults.hidden = !run;
  if (!run) {
    state.renderedDiscoveryRun = null;
    return;
  }
  if (state.renderedDiscoveryRun === run) return;
  state.renderedDiscoveryRun = run;
  elements.applyDiscovery.hidden = !run.findings.length;

  elements.discoveryWarnings.replaceChildren();
  elements.discoveryWarnings.hidden = !run.warnings.length;
  run.warnings.forEach((warning) => elements.discoveryWarnings.append(node("div", "", warning)));
  elements.discoveryFindings.replaceChildren();
  if (!run.findings.length) {
    elements.discoveryFindings.append(node("div", "discovery-empty", "No mDNS services were observed on this interface. This does not prove that no devices exist; review the visibility warning above."));
    return;
  }

  run.findings.forEach((finding) => {
    const card = node("article", "discovery-finding");
    const head = node("div", "discovery-finding-head");
    const title = node("div", "discovery-finding-title");
    title.append(node("b", "", finding.name), node("small", "", `mDNS · ${finding.serviceType} · ${new Date(finding.observedAt).toLocaleString()}`));
    const matched = state.entities.find((entity) => entity.id === finding.matchedEntityId);
    const matchText = finding.matchStatus === "SUGGESTED"
      ? `Suggested match: ${matched?.name || "existing entity"} (${finding.matchEvidence.join(", ")})`
      : finding.matchStatus === "AMBIGUOUS"
        ? `Ambiguous match: ${finding.matchEvidence.join(", ")}`
        : "No matching inventory entity";
    head.append(title, node("span", `discovery-match${finding.matchStatus === "AMBIGUOUS" ? " ambiguous" : ""}`, matchText));
    card.append(head);

    const details = node("div", "discovery-finding-meta");
    details.textContent = [
      finding.identifiedSystem
        ? `${finding.identifiedSystem} candidate · observed in ${finding.identificationEvidence}`
        : "",
      `Advertised service: ${finding.serviceName}`,
      finding.hostName ? `Host: ${finding.hostName}` : "",
      finding.port != null ? `Port: ${finding.port}` : "",
      Object.keys(finding.properties || {}).length
        ? `Advertisement: ${Object.entries(finding.properties).map(([key, value]) => `${key}=${value}`).join(", ")}`
        : "",
      finding.networkAssociationStatus === "UNIQUE"
        ? `Segment: ${finding.networkName} (${finding.vlan == null ? "VLAN unknown" : `VLAN ${finding.vlan}`})`
        : finding.networkAssociationStatus === "AMBIGUOUS" ? "Segment association unresolved" : "No configured segment match"
    ].filter(Boolean).join(" · ");
    card.append(details);

    const identifiers = node("div", "discovery-identifiers");
    finding.addresses.forEach((address) => identifiers.append(node("span", "", address)));
    finding.hardwareAddresses.forEach((address) => identifiers.append(node("span", "", address)));
    if (finding.hostName) identifiers.append(node("span", "", finding.hostName));
    card.append(identifiers);

    const review = node("div", "discovery-review-grid");
    const actionLabel = node("label", "discovery-review-field");
    actionLabel.append(node("span", "", "Review action"));
    const action = document.createElement("select");
    action.className = "discovery-action";
    [
      ["DEFER", "Defer for later"],
      ["IGNORE", "Ignore finding"],
      ["CREATE", "Create inventory entity"],
      ["UPDATE", "Update existing entity"]
    ].forEach(([value, label]) => {
      const option = document.createElement("option");
      option.value = value;
      option.textContent = label;
      action.append(option);
    });
    actionLabel.append(action);
    review.append(actionLabel);

    const createNameLabel = node("label", "discovery-review-field create-review-field");
    createNameLabel.append(node("span", "", "New entity name"));
    const createName = document.createElement("input");
    createName.className = "discovery-create-name";
    createName.value = finding.name;
    createName.maxLength = 80;
    createNameLabel.append(createName);

    const typeLabel = node("label", "discovery-review-field create-review-field");
    typeLabel.append(node("span", "", "Entity type"));
    const typeSelect = document.createElement("select");
    typeSelect.className = "discovery-create-type";
    [
      ["HARDWARE", "Hardware"],
      ["SOFTWARE", "Software"],
      ["SERVICE", "Service"]
    ].forEach(([value, label]) => {
      const option = document.createElement("option");
      option.value = value;
      option.textContent = label;
      typeSelect.append(option);
    });
    typeSelect.value = finding.identifiedSystem === "Home Assistant" ? "SERVICE" : "HARDWARE";
    typeLabel.append(typeSelect);

    const createVlanLabel = node("label", "discovery-review-field create-review-field");
    createVlanLabel.append(node("span", "", "New entity VLAN"));
    const createVlan = makeVlanSelect(finding.networkAssociationStatus === "UNIQUE" ? finding.vlan : null);
    createVlan.className = "discovery-create-vlan";
    createVlanLabel.append(createVlan);
    review.append(createNameLabel, typeLabel, createVlanLabel);

    const updateTargetLabel = node("label", "discovery-review-field update-review-field");
    updateTargetLabel.append(node("span", "", "Inventory entity to update"));
    const targetSelect = document.createElement("select");
    targetSelect.className = "discovery-update-target";
    const targetPlaceholder = document.createElement("option");
    targetPlaceholder.value = "";
    targetPlaceholder.textContent = "Choose an entity";
    targetSelect.append(targetPlaceholder);
    state.entities.slice().sort((a, b) => a.name.localeCompare(b.name)).forEach((entity) => {
      const option = document.createElement("option");
      option.value = entity.id;
      option.textContent = `${entity.name} · ${entityType(entity.type).label}`;
      option.selected = entity.id === finding.matchedEntityId && finding.matchStatus === "SUGGESTED";
      targetSelect.append(option);
    });
    updateTargetLabel.append(targetSelect);

    const updateNameLabel = node("label", "discovery-review-field update-review-field");
    updateNameLabel.append(node("span", "", "Optional rename"));
    const updateNameWrap = node("span", "discovery-update-name");
    const updateNameToggle = document.createElement("input");
    updateNameToggle.type = "checkbox";
    updateNameToggle.className = "discovery-update-name-toggle";
    updateNameWrap.append(updateNameToggle, document.createTextNode(" Replace existing name"));
    const updateName = document.createElement("input");
    updateName.className = "discovery-update-name-value";
    updateName.value = matched?.name || finding.name;
    updateName.disabled = true;
    updateName.maxLength = 80;
    updateNameLabel.append(updateNameWrap, updateName);

    const updateVlanLabel = node("label", "discovery-review-field update-review-field");
    updateVlanLabel.append(node("span", "", "Optional VLAN change"));
    const updateVlan = makeVlanSelect(null, true);
    updateVlan.className = "discovery-update-vlan";
    const noVlan = document.createElement("option");
    noVlan.value = "NONE";
    noVlan.textContent = "Remove VLAN assignment";
    updateVlan.append(noVlan);
    updateVlanLabel.append(updateVlan);
    review.append(updateTargetLabel, updateNameLabel, updateVlanLabel);
    card.append(review);

    const updateNameField = $(".discovery-update-name-value", card);
    const toggleFields = () => {
      const creating = action.value === "CREATE";
      const updating = action.value === "UPDATE";
      $$(".create-review-field", card).forEach((field) => { field.hidden = !creating; });
      $$(".update-review-field", card).forEach((field) => { field.hidden = !updating; });
      updateNameField.disabled = !updating || !$(".discovery-update-name-toggle", card).checked;
    };
    action.addEventListener("change", toggleFields);
    $(".discovery-update-name-toggle", card).addEventListener("change", toggleFields);
    targetSelect.addEventListener("change", () => {
      const entity = state.entities.find((item) => item.id === targetSelect.value);
      if (entity && !$(".discovery-update-name-toggle", card).checked) updateNameField.value = entity.name;
    });
    toggleFields();
    elements.discoveryFindings.append(card);
  });
}

async function startDiscovery() {
  const selected = state.discoveryInterfaces.find((iface) => interfaceKey(iface) === elements.discoveryInterface.value);
  if (!selected) return;
  const methods = $$("input:checked", elements.discoveryMethodList).map((input) => input.value);
  state.discoveryLoading = true;
  state.discoveryMessage = `Checking mDNS advertisements on ${selected.displayName} (${selected.address}/${selected.prefixLength})…`;
  renderDiscovery();
  try {
    state.discoveryRun = await request("/api/discovery/runs", {
      method: "POST",
      body: JSON.stringify({
        interfaceName: selected.interfaceName,
        address: selected.address,
        methods,
        scopeConfirmed: elements.discoveryScopeConfirmation.checked
      })
    });
    state.discoveryMessage = state.discoveryRun.status === "PARTIAL"
      ? `Discovery completed with ${state.discoveryRun.findings.length} finding(s) and partial method results.`
      : `Discovery completed on ${selected.address}/${selected.prefixLength}: ${state.discoveryRun.findings.length} finding(s). No inventory changes have been applied.`;
  } catch (error) {
    state.discoveryMessage = `Could not complete discovery: ${error.message}`;
  } finally {
    state.discoveryLoading = false;
    renderDiscovery();
  }
}

async function applyDiscovery() {
  if (!state.discoveryRun) return;
  const cards = $$(".discovery-finding", elements.discoveryFindings);
  const decisions = cards.map((card, index) => {
    const action = $(".discovery-action", card).value;
    const createVlanValue = $(".discovery-create-vlan", card).value;
    const updateVlanValue = $(".discovery-update-vlan", card).value;
    return {
      action,
      finding: state.discoveryRun.findings[index],
      entityId: $(".discovery-update-target", card).value || null,
      name: action === "UPDATE"
        ? $(".discovery-update-name-value", card).value.trim()
        : $(".discovery-create-name", card).value.trim(),
      type: action === "CREATE" ? $(".discovery-create-type", card).value : null,
      vlan: action === "CREATE"
        ? (createVlanValue === "NONE" ? null : Number(createVlanValue))
        : updateVlanValue === "NONE" ? null : updateVlanValue === "KEEP" ? null : Number(updateVlanValue),
      updateName: action === "UPDATE" && $(".discovery-update-name-toggle", card).checked,
      updateVlan: action === "UPDATE" && updateVlanValue !== "KEEP"
    };
  });
  elements.applyDiscovery.disabled = true;
  try {
    const result = await request("/api/discovery/apply", {
      method: "POST",
      body: JSON.stringify(decisions)
    });
    state.discoveryRun = null;
    state.discoveryMessage = `Review saved: ${result.created} created, ${result.updated} updated, ${result.ignored} ignored, ${result.deferred} deferred.`;
    await refresh();
    renderDiscovery();
    notify(state.discoveryMessage);
  } catch (error) {
    state.discoveryMessage = `Could not apply discovery review: ${error.message}`;
    renderDiscovery();
  } finally {
    elements.applyDiscovery.disabled = false;
  }
}

function openDialog(entity = null, defaultType = null) {
  const form = elements.entityForm;
  form.reset();
  form.elements.id.value = entity?.id || "";
  elements.dialogTitle.textContent = entity ? "Edit entity" : "Add entity";
  elements.dialogEyebrow.textContent = entity ? "UPDATE COMPONENT" : "NEW COMPONENT";
  elements.saveButton.textContent = entity ? "Save changes" : "Save entity";
  if (entity) {
    form.elements.name.value = entity.name;
    form.elements.type.value = entity.type;
    form.elements.acquisitionState.value = entity.acquisitionState;
    form.elements.implementationState.value = entity.implementationState || "NOT_IMPLEMENTED";
    form.elements.role.value = entity.role;
    form.elements.vlan.value = entity.vlan ?? "";
    form.elements.subnets.value = (entity.subnets || []).join("\n");
    form.elements.requiredNetworkAccess.value = entity.requiredNetworkAccess.join(", ");
    form.elements.description.value = entity.description;
  } else {
    form.elements.implementationState.value = "NOT_IMPLEMENTED";
    if (defaultType) form.elements.type.value = defaultType;
  }
  toggleSubnetsField();
  elements.identifiersContainer.replaceChildren();
  if (entity?.identifiers?.length) {
    entity.identifiers.forEach((ident) => {
      elements.identifiersContainer.append(renderIdentifierRow(ident));
    });
  }
  elements.pricingLinksContainer.replaceChildren();
  if (entity?.pricingLinks?.length) {
    entity.pricingLinks.forEach((link) => {
      elements.pricingLinksContainer.append(renderPricingLinkRow(link));
    });
  }
  elements.relationshipOptions.replaceChildren();
  const others = state.entities.filter((item) => item.id !== entity?.id).sort((a, b) => a.name.localeCompare(b.name));
  if (!others.length) elements.relationshipOptions.append(node("span", "no-relationships", "Add other entities first to create links."));
  others.forEach((item) => {
    const label = node("label", "relationship-choice");
    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.name = "linksTo";
    checkbox.value = item.id;
    checkbox.checked = entity?.linksTo.includes(item.id) || false;
    label.append(checkbox, document.createTextNode(`${item.name} · ${entityType(item.type).label}`));
    elements.relationshipOptions.append(label);
  });
  elements.entityDialog.showModal();
  form.elements.name.focus();
}

async function deleteEntity(entity) {
  if (!confirm(`Delete "${entity.name}"? Any links to this entity will also be removed.`)) return;
  try {
    await request(`/api/entities/${encodeURIComponent(entity.id)}`, { method: "DELETE" });
    await refresh();
    notify(`${entity.name} deleted.`);
  } catch (error) {
    notify(`Could not delete entity: ${error.message}`, true);
  }
}

elements.entityForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const data = new FormData(form);
  const id = data.get("id");
  const identifiers = $$(".identifier-row", form).map((row) => {
    const id = $(".identifier-select-type", row).value;
    const name = $(".identifier-input-name", row).value.trim();
    const portVal = $(".identifier-input-port", row)?.value.trim();
    if (!name) return null;
    return {
      id,
      name,
      port: portVal !== "" && !isNaN(Number(portVal)) ? Number(portVal) : null
    };
  }).filter(Boolean);

  const pricingLinks = $$(".pricing-link-row", form).map((row) => {
    const title = $(".pricing-input-title", row).value.trim();
    const priceVal = $(".pricing-input-price", row).value.trim();
    const url = $(".pricing-input-url", row).value.trim();
    if (!url) return null;
    return {
      url,
      title: title || null,
      price: priceVal !== "" && !isNaN(Number(priceVal)) ? Number(priceVal) : null
    };
  }).filter(Boolean);

  const payload = {
    name: data.get("name"),
    type: data.get("type"),
    role: data.get("role"),
    acquisitionState: data.get("acquisitionState"),
    implementationState: data.get("implementationState") || "NOT_IMPLEMENTED",
    description: data.get("description"),
    vlan: data.get("vlan") ? Number(data.get("vlan")) : null,
    subnets: data.get("type") === "NETWORK" ? data.get("subnets").split(/[\n,]/).map((value) => value.trim()).filter(Boolean) : [],
    requiredNetworkAccess: data.get("requiredNetworkAccess").split(",").map((value) => value.trim()).filter(Boolean),
    linksTo: $$('input[name="linksTo"]:checked', form).map((input) => input.value),
    identifiers: identifiers,
    pricingLinks: pricingLinks
  };
  try {
    await request(id ? `/api/entities/${encodeURIComponent(id)}` : "/api/entities", {
      method: id ? "PUT" : "POST",
      body: JSON.stringify(payload)
    });
    elements.entityDialog.close();
    await refresh();
    notify(id ? "Entity updated." : "Entity added.");
  } catch (error) {
    notify(`Could not save entity: ${error.message}`, true);
  }
});

elements.addIdentifierBtn.addEventListener("click", () => {
  elements.identifiersContainer.append(renderIdentifierRow());
});

elements.addPricingLinkBtn.addEventListener("click", () => {
  elements.pricingLinksContainer.append(renderPricingLinkRow());
});

elements.addButtons.forEach((button) => button.addEventListener("click", () => openDialog(null, button.dataset.add || null)));
elements.viewButtons.forEach((button) => button.addEventListener("click", () => setView(button.dataset.view)));
elements.goButtons.forEach((button) => button.addEventListener("click", () => setView(button.dataset.go)));
elements.closeDialogButtons.forEach((button) => button.addEventListener("click", () => elements.entityDialog.close()));
elements.entityForm.elements.type.addEventListener("change", toggleSubnetsField);
elements.discoveryInterface.addEventListener("change", () => {
  state.discoveryInterfaceIndex = elements.discoveryInterface.value;
  elements.discoveryScopeConfirmation.checked = false;
  state.discoveryMessage = "Confirm that you are authorized to inspect the selected local interface.";
  renderDiscovery();
});
elements.discoveryScopeConfirmation.addEventListener("change", renderDiscovery);
elements.discoveryMethodList.addEventListener("change", renderDiscovery);
elements.startDiscovery.addEventListener("click", startDiscovery);
elements.applyDiscovery.addEventListener("click", applyDiscovery);
elements.searchInput.addEventListener("input", renderInventory);
elements.typeFilter.addEventListener("change", renderInventory);
elements.stateFilter.addEventListener("change", renderInventory);
if (elements.implFilter) elements.implFilter.addEventListener("change", renderInventory);
elements.topologyCanvas.addEventListener("scroll", drawConnections);
window.addEventListener("resize", () => requestAnimationFrame(drawConnections));
window.addEventListener("keydown", (event) => {
  if (event.key === "Escape" && elements.entityDialog.open) elements.entityDialog.close();
});

refresh();
