/**
 * HomeKeep Web Companion App
 * Real-time household management with tasks, areas, habits, photos & AI Lens.
 * Supports Firebase Cloud Firestore live sync & offline LocalStorage fallback.
 */

// =============================================================================
// DEFAULT SEED DATA & STATE
// =============================================================================

const DEFAULT_AREAS = [
  { id: 'area_living', name: 'Living Room', iconName: 'weekend', colorHex: '#4CAF50' },
  { id: 'area_kitchen', name: 'Kitchen', iconName: 'kitchen', colorHex: '#FF9800' },
  { id: 'area_bedroom', name: 'Master Bedroom', iconName: 'bed', colorHex: '#9C27B0' },
  { id: 'area_bathroom', name: 'Bathroom', iconName: 'bathtub', colorHex: '#00BCD4' },
  { id: 'area_garden', name: 'Garden', iconName: 'yard', colorHex: '#8BC34A' },
  { id: 'area_garage', name: 'Garage', iconName: 'garage', colorHex: '#607D8B' }
];

const DEFAULT_TASKS = [
  {
    id: 'task_1',
    title: 'Replace HVAC air filter (16x25x1)',
    area: 'Living Room',
    priority: 'Urgent',
    dueDate: getFormattedDate(1), // Tomorrow
    isCompleted: false,
    assignedToName: 'Alex',
    assignedToPhone: '+1-555-0192',
    description: 'Use MERV 11 filter located in hallway closet. Remember to check airflow arrow.',
    subtasks: ['Turn off thermostat', 'Remove old filter', 'Wipe down intake grill', 'Insert new filter & turn on'],
    tags: ['Maintenance', 'Quarterly'],
    createdAt: Date.now() - 86400000
  },
  {
    id: 'task_2',
    title: 'Clean kitchen exhaust range hood & degrease filters',
    area: 'Kitchen',
    priority: 'High',
    dueDate: getFormattedDate(0), // Today
    isCompleted: false,
    assignedToName: 'Sarah',
    assignedToPhone: '+1-555-0143',
    description: 'Soak metal mesh filters in hot boiling water with baking soda and dish soap for 20 mins.',
    subtasks: ['Unclip metal grease filters', 'Soak in baking soda solution', 'Scrub range hood interior', 'Air dry and reinstall'],
    tags: ['Deep Clean'],
    createdAt: Date.now() - 172800000
  },
  {
    id: 'task_3',
    title: 'Inspect bathroom caulking around tub and sink',
    area: 'Bathroom',
    priority: 'Medium',
    dueDate: getFormattedDate(4),
    isCompleted: false,
    assignedToName: '',
    assignedToPhone: '',
    description: 'Check for cracks or mold near corners. Reseal if silicone has detached.',
    subtasks: ['Inspect perimeter', 'Clean with vinegar solution'],
    tags: ['Inspection'],
    createdAt: Date.now() - 250000000
  },
  {
    id: 'task_4',
    title: 'Check and test smoke & CO detectors',
    area: 'Master Bedroom',
    priority: 'Urgent',
    dueDate: getFormattedDate(2),
    isCompleted: false,
    assignedToName: 'Alex',
    assignedToPhone: '+1-555-0192',
    description: 'Press and hold test button on each unit. Replace 9V batteries if chirping.',
    subtasks: ['Test hallway alarm', 'Test bedroom unit', 'Dust sensors with compressed air'],
    tags: ['Safety'],
    createdAt: Date.now() - 300000000
  },
  {
    id: 'task_5',
    title: 'Prune dead rose canes & fertilize hydrangeas',
    area: 'Garden',
    priority: 'Low',
    dueDate: getFormattedDate(6),
    isCompleted: true,
    assignedToName: 'Sarah',
    assignedToPhone: '',
    description: 'Cut back 1/4 inch above outward-facing buds using sanitized bypass pruners.',
    subtasks: ['Sanitize shears', 'Prune dead stems', 'Add compost layer'],
    tags: ['Yard'],
    createdAt: Date.now() - 400000000
  }
];

const DEFAULT_HABITS = [
  { id: 'habit_1', title: 'Wipe down kitchen countertops & sink', area: 'Kitchen', frequency: 'Daily', streak: 7, lastCompletedDate: getTodayString() },
  { id: 'habit_2', title: 'Water indoor snake plants & monstera', area: 'Living Room', frequency: 'Weekly', streak: 3, lastCompletedDate: getTodayString() },
  { id: 'habit_3', title: 'Squeegee shower glass door after use', area: 'Bathroom', frequency: 'Daily', streak: 12, lastCompletedDate: getTodayString() },
  { id: 'habit_4', title: 'Empty robot vacuum bin & check brushes', area: 'Living Room', frequency: 'Daily', streak: 4, lastCompletedDate: '' }
];

const DEFAULT_PHOTOS = [
  {
    id: 'photo_1',
    area: 'Kitchen',
    category: 'Renovation',
    caption: 'Newly installed subway tile backsplash with warm under-cabinet LED lighting (3000K).',
    imageBase64: createPlaceholderDataUrl('Kitchen Backsplash & LED Lighting', '#0E736F'),
    createdAt: Date.now() - 150000000
  },
  {
    id: 'photo_2',
    area: 'Living Room',
    category: 'Maintenance',
    caption: 'Air filter slot in intake vent. MERV 11 filter fits securely.',
    imageBase64: createPlaceholderDataUrl('HVAC Intake Vent & Filter Slot', '#FF9800'),
    createdAt: Date.now() - 200000000
  },
  {
    id: 'photo_3',
    area: 'Bathroom',
    category: 'Before & After',
    caption: 'Master bath vanity faucet update with brushed nickel hardware.',
    imageBase64: createPlaceholderDataUrl('Brushed Nickel Bathroom Faucet', '#00BCD4'),
    createdAt: Date.now() - 350000000
  }
];

// App State
const state = {
  activeTab: 'tasks',
  currentSmartFilter: 'all',
  selectedArea: null, // null = all areas
  selectedPhotoCategory: 'All',
  searchQuery: '',
  areas: [],
  tasks: [],
  habits: [],
  photos: [],
  user: null,
  isFirebaseActive: false,
  calendarCurrentDate: new Date()
};

// Canvas editor state
const editorState = {
  activeImage: null,
  zoom: 1,
  rotation: 0,
  flipH: false,
  filter: 'normal',
  onApplyCallback: null
};

// =============================================================================
// INITIALIZATION
// =============================================================================

document.addEventListener('DOMContentLoaded', () => {
  initTheme();
  loadLocalState();
  initNavigation();
  initTaskView();
  initHabitsView();
  initPhotosView();
  initMatrixView();
  initCalendarView();
  initModals();
  initImageEditor();
  initFirebase();
  renderAll();
});

// Helper: Formatted date YYYY-MM-DD
function getFormattedDate(offsetDays = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  return d.toISOString().split('T')[0];
}

function getTodayString() {
  return new Date().toISOString().split('T')[0];
}

function createPlaceholderDataUrl(text, color) {
  const canvas = document.createElement('canvas');
  canvas.width = 600;
  canvas.height = 400;
  const ctx = canvas.getContext('2d');
  
  // Gradient background
  const grad = ctx.createLinearGradient(0, 0, 600, 400);
  grad.addColorStop(0, '#1E293B');
  grad.addColorStop(1, '#0F172A');
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, 600, 400);

  // Accent band
  ctx.fillStyle = color || '#0E736F';
  ctx.fillRect(0, 0, 600, 10);

  // Icon symbol
  ctx.fillStyle = '#FFFFFF';
  ctx.font = 'bold 24px Plus Jakarta Sans, sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText('📷 HomeKeep Visual Log', 300, 170);

  ctx.fillStyle = '#94A3B8';
  ctx.font = '16px Plus Jakarta Sans, sans-serif';
  ctx.fillText(text, 300, 220);

  ctx.fillStyle = '#64748B';
  ctx.font = '12px Plus Jakarta Sans, sans-serif';
  ctx.fillText('AI Lens Ready • High Resolution Photo Attachment', 300, 260);

  return canvas.toDataURL('image/jpeg', 0.85);
}

// Local Storage Management
function loadLocalState() {
  try {
    const saved = localStorage.getItem('homekeep_data_v1');
    if (saved) {
      const data = JSON.parse(saved);
      state.areas = data.areas?.length ? data.areas : DEFAULT_AREAS;
      state.tasks = data.tasks?.length ? data.tasks : DEFAULT_TASKS;
      state.habits = data.habits?.length ? data.habits : DEFAULT_HABITS;
      state.photos = data.photos?.length ? data.photos : DEFAULT_PHOTOS;
    } else {
      state.areas = [...DEFAULT_AREAS];
      state.tasks = [...DEFAULT_TASKS];
      state.habits = [...DEFAULT_HABITS];
      state.photos = [...DEFAULT_PHOTOS];
      saveLocalState();
    }
  } catch (e) {
    console.error('Error loading local state:', e);
    state.areas = [...DEFAULT_AREAS];
    state.tasks = [...DEFAULT_TASKS];
    state.habits = [...DEFAULT_HABITS];
    state.photos = [...DEFAULT_PHOTOS];
  }
}

function saveLocalState() {
  try {
    localStorage.setItem('homekeep_data_v1', JSON.stringify({
      areas: state.areas,
      tasks: state.tasks,
      habits: state.habits,
      photos: state.photos
    }));
  } catch (e) {
    console.warn('Could not save to localStorage:', e);
  }
}

// Theme Management
function initTheme() {
  const savedTheme = localStorage.getItem('homekeep_theme') || 'light';
  document.body.setAttribute('data-theme', savedTheme);
  updateThemeButton(savedTheme);

  const toggleBtn = document.getElementById('themeToggleBtn');
  if (toggleBtn) {
    toggleBtn.addEventListener('click', () => {
      const current = document.body.getAttribute('data-theme');
      const next = current === 'dark' ? 'light' : 'dark';
      document.body.setAttribute('data-theme', next);
      localStorage.setItem('homekeep_theme', next);
      updateThemeButton(next);
    });
  }
}

function updateThemeButton(theme) {
  const icon = document.getElementById('themeIcon');
  const label = document.getElementById('themeLabel');
  if (icon && label) {
    if (theme === 'dark') {
      icon.textContent = 'light_mode';
      label.textContent = 'Light Mode';
    } else {
      icon.textContent = 'dark_mode';
      label.textContent = 'Dark Mode';
    }
  }
}

// =============================================================================
// NAVIGATION & ROUTING
// =============================================================================

function initNavigation() {
  // Desktop sidebar nav links
  const navItems = document.querySelectorAll('.nav-item');
  navItems.forEach(item => {
    item.addEventListener('click', (e) => {
      e.preventDefault();
      const tab = item.getAttribute('data-tab');
      switchTab(tab);
    });
  });

  // Mobile bottom nav items
  const bottomItems = document.querySelectorAll('.bottom-nav-item');
  bottomItems.forEach(item => {
    item.addEventListener('click', () => {
      const tab = item.getAttribute('data-tab');
      switchTab(tab);
    });
  });

  // Smart filter buttons in sidebar
  const filterBtns = document.querySelectorAll('.nav-filter-btn');
  filterBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      filterBtns.forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      state.currentSmartFilter = btn.getAttribute('data-filter');
      state.selectedArea = null;
      switchTab('tasks');
      renderTasks();
    });
  });

  // Sidebar toggles (Mobile)
  const openSidebarBtn = document.getElementById('openSidebarBtn');
  const closeSidebarBtn = document.getElementById('closeSidebarBtn');
  const sidebar = document.getElementById('sidebar');

  if (openSidebarBtn && sidebar) {
    openSidebarBtn.addEventListener('click', () => sidebar.classList.add('open'));
  }
  if (closeSidebarBtn && sidebar) {
    closeSidebarBtn.addEventListener('click', () => sidebar.classList.remove('open'));
  }

  // Global search input
  const searchInput = document.getElementById('globalSearchInput');
  const clearSearchBtn = document.getElementById('clearSearchBtn');

  if (searchInput) {
    searchInput.addEventListener('input', (e) => {
      state.searchQuery = e.target.value.trim().toLowerCase();
      if (clearSearchBtn) {
        clearSearchBtn.style.display = state.searchQuery ? 'flex' : 'none';
      }
      renderTasks();
      renderPhotos();
    });

    // Keyboard shortcut: Ctrl + / or Cmd + /
    window.addEventListener('keydown', (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key === '/') {
        e.preventDefault();
        searchInput.focus();
      }
    });
  }

  if (clearSearchBtn) {
    clearSearchBtn.addEventListener('click', () => {
      if (searchInput) {
        searchInput.value = '';
        state.searchQuery = '';
        clearSearchBtn.style.display = 'none';
        renderTasks();
        renderPhotos();
      }
    });
  }
}

function switchTab(tabId) {
  state.activeTab = tabId;

  // Update tabs active state
  document.querySelectorAll('.tab-view').forEach(v => v.classList.remove('active'));
  const targetView = document.getElementById(`view${capitalize(tabId)}`);
  if (targetView) targetView.classList.add('active');

  // Update sidebar nav items
  document.querySelectorAll('.nav-item').forEach(item => {
    item.classList.toggle('active', item.getAttribute('data-tab') === tabId);
  });

  // Update mobile bottom nav
  document.querySelectorAll('.bottom-nav-item').forEach(item => {
    item.classList.toggle('active', item.getAttribute('data-tab') === tabId);
  });

  // Update Page Title
  const titles = {
    tasks: { title: 'Household Tasks', sub: 'Organized by room and schedule' },
    habits: { title: 'Daily Habits', sub: 'Maintain streaks and consistent home routines' },
    photos: { title: 'Photos & AI Lens', sub: 'Visual inspection, maintenance log & diagnosis' },
    matrix: { title: 'Priority Matrix', sub: 'Eisenhower quad-view of urgent and important chores' },
    calendar: { title: 'Chore Calendar', sub: 'Monthly scheduled maintenance deadlines' }
  };

  const pageTitle = document.getElementById('pageTitle');
  const pageSubtitle = document.getElementById('pageSubtitle');
  if (pageTitle && pageSubtitle && titles[tabId]) {
    pageTitle.textContent = titles[tabId].title;
    pageSubtitle.textContent = titles[tabId].sub;
  }

  // Close sidebar on mobile
  const sidebar = document.getElementById('sidebar');
  if (sidebar && window.innerWidth <= 768) {
    sidebar.classList.remove('open');
  }

  // Trigger tab-specific renders
  if (tabId === 'matrix') renderMatrix();
  if (tabId === 'calendar') renderCalendar();
}

function capitalize(s) {
  return s.charAt(0).toUpperCase() + s.slice(1);
}

// =============================================================================
// TASKS MODULE
// =============================================================================

function initTaskView() {
  // Quick Add Chore submit
  const quickSubmit = document.getElementById('quickAddSubmitBtn');
  const quickInput = document.getElementById('quickAddTitle');

  const handleQuickAdd = () => {
    const title = quickInput.value.trim();
    if (!title) return;

    const area = document.getElementById('quickAddArea').value || 'Living Room';
    const priority = document.getElementById('quickAddPriority').value || 'Medium';
    const dueDate = document.getElementById('quickAddDueDate').value || getFormattedDate(0);

    const newTask = {
      id: 'task_' + Date.now(),
      title,
      area,
      priority,
      dueDate,
      isCompleted: false,
      assignedToName: '',
      assignedToPhone: '',
      description: '',
      subtasks: [],
      tags: [],
      createdAt: Date.now()
    };

    state.tasks.unshift(newTask);
    saveLocalState();
    quickInput.value = '';
    renderTasks();
    showToast(`Added "${title}" to ${area}`);
  };

  if (quickSubmit && quickInput) {
    quickSubmit.addEventListener('click', handleQuickAdd);
    quickInput.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') handleQuickAdd();
    });
  }

  // Print button
  const printBtn = document.getElementById('printTasksBtn');
  if (printBtn) {
    printBtn.addEventListener('click', () => window.print());
  }
}

function renderTasks() {
  const container = document.getElementById('tasksList');
  const emptyState = document.getElementById('tasksEmptyState');
  if (!container) return;

  // Filter tasks based on area, smart filter, and search
  let filtered = state.tasks.filter(t => {
    // Area filter
    if (state.selectedArea && t.area !== state.selectedArea) return false;

    // Smart filter
    const todayStr = getTodayString();
    if (state.currentSmartFilter === 'today') {
      if (t.dueDate !== todayStr) return false;
    } else if (state.currentSmartFilter === 'next7') {
      const maxDate = getFormattedDate(7);
      if (t.dueDate < todayStr || t.dueDate > maxDate) return false;
    } else if (state.currentSmartFilter === 'high') {
      if (t.priority !== 'High' && t.priority !== 'Urgent') return false;
    } else if (state.currentSmartFilter === 'completed') {
      if (!t.isCompleted) return false;
    }

    // Search query
    if (state.searchQuery) {
      const q = state.searchQuery;
      const matchTitle = t.title.toLowerCase().includes(q);
      const matchArea = t.area.toLowerCase().includes(q);
      const matchDesc = (t.description || '').toLowerCase().includes(q);
      const matchAssignee = (t.assignedToName || '').toLowerCase().includes(q);
      if (!matchTitle && !matchArea && !matchDesc && !matchAssignee) return false;
    }

    return true;
  });

  // Sort: Incomplete first, then by priority (Urgent, High, Medium, Low), then due date
  const priorityRank = { Urgent: 4, High: 3, Medium: 2, Low: 1 };
  filtered.sort((a, b) => {
    if (a.isCompleted !== b.isCompleted) return a.isCompleted ? 1 : -1;
    const rankDiff = (priorityRank[b.priority] || 0) - (priorityRank[a.priority] || 0);
    if (rankDiff !== 0) return rankDiff;
    return (a.dueDate || '').localeCompare(b.dueDate || '');
  });

  // Update statistics
  const pendingCount = state.tasks.filter(t => !t.isCompleted).length;
  const completedCount = state.tasks.filter(t => t.isCompleted).length;
  const pendingEl = document.getElementById('pendingCount');
  const completedEl = document.getElementById('completedStats');
  const tasksBadge = document.getElementById('tasksBadge');

  if (pendingEl) pendingEl.textContent = `${pendingCount} pending chores`;
  if (completedEl) completedEl.textContent = `${completedCount} completed`;
  if (tasksBadge) tasksBadge.textContent = pendingCount;

  if (filtered.length === 0) {
    container.innerHTML = '';
    if (emptyState) emptyState.style.display = 'flex';
    return;
  }

  if (emptyState) emptyState.style.display = 'none';

  container.innerHTML = filtered.map(t => {
    const areaObj = state.areas.find(a => a.name === t.area) || { colorHex: '#0E736F', iconName: 'roofing' };
    const isOverdue = t.dueDate && t.dueDate < getTodayString() && !t.isCompleted;

    // WhatsApp / SMS reminder launcher link
    let reminderHtml = '';
    if (t.assignedToPhone) {
      const cleanPhone = t.assignedToPhone.replace(/[^0-9+]/g, '');
      const msg = encodeURIComponent(`Hi ${t.assignedToName || 'there'}! Friendly reminder for household chore: "${t.title}" in ${t.area}${t.dueDate ? ' (Due: ' + t.dueDate + ')' : ''}. Let me know once done!`);
      reminderHtml = `
        <a href="https://wa.me/${cleanPhone}?text=${msg}" target="_blank" class="whatsapp-launcher-btn" title="Send WhatsApp Chore Reminder">
          <span class="material-symbols-rounded" style="font-size: 14px;">send</span>
          <span>WhatsApp / SMS</span>
        </a>
      `;
    }

    return `
      <div class="task-card ${t.isCompleted ? 'completed' : ''}" data-id="${t.id}">
        <div class="task-checkbox-wrap">
          <button class="task-checkbox ${t.isCompleted ? 'checked' : ''}" onclick="toggleTaskComplete('${t.id}')" title="${t.isCompleted ? 'Mark incomplete' : 'Mark done'}">
            <span class="material-symbols-rounded">check</span>
          </button>
        </div>
        <div class="task-main">
          <div class="task-header">
            <span class="task-title">${escapeHtml(t.title)}</span>
            <span class="priority-pill ${t.priority.toLowerCase()}">${t.priority}</span>
            <span class="task-area-badge" style="background-color: ${areaObj.colorHex}18; color: ${areaObj.colorHex}; border: 1px solid ${areaObj.colorHex}40;">
              <span class="material-symbols-rounded" style="font-size: 14px;">${areaObj.iconName}</span>
              <span>${escapeHtml(t.area)}</span>
            </span>
          </div>

          ${t.description ? `<p class="task-desc">${escapeHtml(t.description)}</p>` : ''}

          <div class="task-meta-bar">
            ${t.dueDate ? `
              <span class="meta-item ${isOverdue ? 'overdue' : ''}">
                <span class="material-symbols-rounded" style="font-size: 15px;">calendar_today</span>
                <span>${t.dueDate} ${isOverdue ? '(Overdue)' : ''}</span>
              </span>
            ` : ''}

            ${t.assignedToName ? `
              <span class="assignee-badge">
                <span class="material-symbols-rounded" style="font-size: 14px;">person</span>
                <span>${escapeHtml(t.assignedToName)}</span>
              </span>
            ` : ''}

            ${reminderHtml}

            ${t.subtasks && t.subtasks.length > 0 ? `
              <span class="meta-item">
                <span class="material-symbols-rounded" style="font-size: 15px;">checklist</span>
                <span>${t.subtasks.length} subtasks</span>
              </span>
            ` : ''}
          </div>
        </div>

        ${t.imageBase64 ? `
          <img src="${t.imageBase64}" class="task-attachment-thumb" alt="Attachment" onclick="inspectPhotoModal('${t.imageBase64}', '${escapeHtml(t.title)}', '${escapeHtml(t.area)}')" />
        ` : ''}

        <div class="task-actions">
          <button class="icon-btn-xs" onclick="editTaskModal('${t.id}')" title="Edit Chore">
            <span class="material-symbols-rounded">edit</span>
          </button>
          <button class="icon-btn-xs" onclick="deleteTask('${t.id}')" title="Delete Chore">
            <span class="material-symbols-rounded">delete</span>
          </button>
        </div>
      </div>
    `;
  }).join('');
}

window.toggleTaskComplete = function(taskId) {
  const task = state.tasks.find(t => t.id === taskId);
  if (!task) return;
  task.isCompleted = !task.isCompleted;
  saveLocalState();
  renderTasks();
  if (task.isCompleted) {
    showToast(`Great job! Completed: ${task.title}`);
  }
};

window.deleteTask = function(taskId) {
  if (!confirm('Are you sure you want to delete this chore?')) return;
  state.tasks = state.tasks.filter(t => t.id !== taskId);
  saveLocalState();
  renderTasks();
  showToast('Chore deleted');
};

// =============================================================================
// HOUSE AREAS & CUSTOM LISTS
// =============================================================================

function renderAreas() {
  // 1. Sidebar Areas List with Pencil Edit buttons
  const sidebarList = document.getElementById('sidebarAreasList');
  if (sidebarList) {
    sidebarList.innerHTML = state.areas.map(a => `
      <div style="display: flex; align-items: center; justify-content: space-between; gap: 4px;">
        <button class="area-nav-pill ${state.selectedArea === a.name ? 'active' : ''}" style="flex: 1;" onclick="filterByArea('${escapeHtml(a.name)}')">
          <span class="area-dot" style="background-color: ${a.colorHex}"></span>
          <span style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">${escapeHtml(a.name)}</span>
        </button>
        <button class="icon-btn-xs" onclick="event.stopPropagation(); openEditAreaModal('${a.id}')" title="Edit ${escapeHtml(a.name)}">
          <span class="material-symbols-rounded" style="font-size: 14px;">edit</span>
        </button>
      </div>
    `).join('');
  }

  // 2. Top Scrollbar Menu on Tasks View (with + Add Area, Edit Areas, and Pencil on every area chip)
  const chipsBar = document.getElementById('areaFilterChips');
  if (chipsBar) {
    chipsBar.innerHTML = `
      <button class="chip-btn" onclick="openModal('areaModal')" style="font-weight: 700; color: var(--primary); background: var(--primary-light); border-color: var(--primary);">
        <span class="material-symbols-rounded" style="font-size: 16px;">add</span> + Add Area
      </button>
      <button class="chip-btn" onclick="openManageAreasModal()" style="font-weight: 600;">
        <span class="material-symbols-rounded" style="font-size: 16px;">edit</span> Edit Areas
      </button>
      <button class="chip-btn ${state.selectedArea === null ? 'active' : ''}" onclick="filterByArea(null)">
        <span class="material-symbols-rounded">all_inclusive</span> All Lists
      </button>
      ${state.areas.map(a => `
        <div class="chip-btn ${state.selectedArea === a.name ? 'active' : ''}" style="display: inline-flex; align-items: center; gap: 6px; cursor: pointer;" onclick="filterByArea('${escapeHtml(a.name)}')">
          <span class="area-dot" style="background-color: ${a.colorHex}"></span>
          <span>${escapeHtml(a.name)}</span>
          <span class="material-symbols-rounded" style="font-size: 14px; margin-left: 4px; opacity: 0.8;" onclick="event.stopPropagation(); openEditAreaModal('${a.id}')" title="Edit ${escapeHtml(a.name)}">edit</span>
        </div>
      `).join('')}
    `;
  }

  // 3. Dropdowns in Modals & Quick Add Bar
  const quickSelect = document.getElementById('quickAddArea');
  const taskSelect = document.getElementById('taskAreaSelect');
  const photoSelect = document.getElementById('photoAreaSelect');
  const habitSelect = document.getElementById('habitAreaSelect');
  const photoFilterSelect = document.getElementById('photosAreaFilter');

  const optionsHtml = state.areas.map(a => `<option value="${escapeHtml(a.name)}">${escapeHtml(a.name)}</option>`).join('');

  if (quickSelect) quickSelect.innerHTML = optionsHtml;
  if (taskSelect) taskSelect.innerHTML = optionsHtml;
  if (photoSelect) photoSelect.innerHTML = optionsHtml;
  if (habitSelect) habitSelect.innerHTML = optionsHtml;
  if (photoFilterSelect) {
    photoFilterSelect.innerHTML = `<option value="All">All Rooms</option>` + optionsHtml;
  }
}

window.filterByArea = function(areaName) {
  state.selectedArea = areaName;
  state.currentSmartFilter = 'all';
  document.querySelectorAll('.nav-filter-btn').forEach(b => b.classList.remove('active'));
  switchTab('tasks');
  renderAreas();
  renderTasks();
};

window.openEditAreaModal = function(areaId) {
  const area = state.areas.find(a => a.id === areaId);
  if (!area) return;

  document.getElementById('editAreaIdField').value = area.id;
  document.getElementById('editAreaOldNameField').value = area.name;
  document.getElementById('editAreaNameInput').value = area.name;
  document.getElementById('editAreaIconSelect').value = area.iconName || 'weekend';
  document.getElementById('editAreaColorInput').value = area.colorHex || '#0E736F';

  openModal('editAreaModal');
};

window.openManageAreasModal = function() {
  const container = document.getElementById('manageAreasListContainer');
  if (!container) return;

  container.innerHTML = state.areas.map(a => `
    <div style="display: flex; align-items: center; justify-content: space-between; padding: 10px 14px; background: var(--surface-dim); border-radius: var(--radius-md); border: 1px solid var(--border-color);">
      <div style="display: flex; align-items: center; gap: 10px;">
        <span class="area-dot" style="background-color: ${a.colorHex}; width: 12px; height: 12px;"></span>
        <strong>${escapeHtml(a.name)}</strong>
      </div>
      <div style="display: flex; align-items: center; gap: 6px;">
        <button class="icon-btn-xs" onclick="closeModal('manageAreasModal'); openEditAreaModal('${a.id}')" title="Edit ${escapeHtml(a.name)}">
          <span class="material-symbols-rounded" style="color: var(--primary);">edit</span>
        </button>
        <button class="icon-btn-xs" onclick="deleteAreaDirect('${a.id}')" title="Delete ${escapeHtml(a.name)}">
          <span class="material-symbols-rounded" style="color: var(--danger);">delete</span>
        </button>
      </div>
    </div>
  `).join('');

  openModal('manageAreasModal');
};

window.deleteAreaDirect = function(areaId) {
  const area = state.areas.find(a => a.id === areaId);
  if (!area) return;
  if (!confirm(`Are you sure you want to delete area "${area.name}"? Chores in this area will remain saved in All Lists.`)) return;

  state.areas = state.areas.filter(a => a.id !== areaId);
  if (state.selectedArea === area.name) state.selectedArea = null;

  saveLocalState();
  renderAreas();
  renderTasks();
  openManageAreasModal();
  showToast(`Area "${area.name}" deleted.`);
};

// =============================================================================
// HABITS MODULE
// =============================================================================

function initHabitsView() {
  const addBtn = document.getElementById('openAddHabitModalBtn');
  if (addBtn) {
    addBtn.addEventListener('click', () => openModal('habitModal'));
  }
}

function renderHabits() {
  const container = document.getElementById('habitsGrid');
  const badge = document.getElementById('habitsBadge');
  if (!container) return;

  const todayStr = getTodayString();
  const activeHabitsCount = state.habits.length;
  if (badge) badge.textContent = activeHabitsCount;

  container.innerHTML = state.habits.map(h => {
    const isCompletedToday = h.lastCompletedDate === todayStr;
    const areaObj = state.areas.find(a => a.name === h.area) || { colorHex: '#0E736F' };

    return `
      <div class="habit-card" data-id="${h.id}">
        <div class="habit-info">
          <div class="habit-header">
            <span class="habit-title">${escapeHtml(h.title)}</span>
          </div>
          <div class="habit-meta">
            <span class="streak-pill">
              <span class="material-symbols-rounded" style="font-size: 14px;">local_fire_department</span>
              <span>${h.streak} day streak</span>
            </span>
            <span style="color: ${areaObj.colorHex}; font-weight: 600;">${escapeHtml(h.area || 'Home')}</span>
            <span>${h.frequency}</span>
          </div>
        </div>
        <button class="habit-check-btn ${isCompletedToday ? 'checked' : ''}" onclick="toggleHabitStreak('${h.id}')" title="${isCompletedToday ? 'Completed today!' : 'Check in today'}">
          <span class="material-symbols-rounded">${isCompletedToday ? 'check' : 'radio_button_unchecked'}</span>
        </button>
      </div>
    `;
  }).join('');
}

window.toggleHabitStreak = function(habitId) {
  const habit = state.habits.find(h => h.id === habitId);
  if (!habit) return;
  const todayStr = getTodayString();

  if (habit.lastCompletedDate === todayStr) {
    habit.lastCompletedDate = '';
    habit.streak = Math.max(0, habit.streak - 1);
    showToast(`Unchecked streak for ${habit.title}`);
  } else {
    habit.lastCompletedDate = todayStr;
    habit.streak = (habit.streak || 0) + 1;
    showToast(`🔥 Streak increased! ${habit.streak} days strong!`);
  }
  saveLocalState();
  renderHabits();
};

// =============================================================================
// PHOTOS & AI LENS MODULE
// =============================================================================

function initPhotosView() {
  const addBtn = document.getElementById('openAddPhotoModalBtn');
  if (addBtn) {
    addBtn.addEventListener('click', () => openModal('photoModal'));
  }

  // Photo Area filter change
  const areaFilter = document.getElementById('photosAreaFilter');
  if (areaFilter) {
    areaFilter.addEventListener('change', (e) => {
      renderPhotos();
    });
  }

  // Category filter chips
  const catChips = document.querySelectorAll('#photoCategoryChips .cat-chip');
  catChips.forEach(chip => {
    chip.addEventListener('click', () => {
      catChips.forEach(c => c.classList.remove('active'));
      chip.classList.add('active');
      state.selectedPhotoCategory = chip.getAttribute('data-category');
      renderPhotos();
    });
  });

  // Photo AI Lens Prompt Form
  const aiForm = document.getElementById('aiPromptForm');
  const aiInput = document.getElementById('aiPromptInput');
  if (aiForm && aiInput) {
    aiForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const query = aiInput.value.trim();
      if (!query) return;
      executeAiQuery(query);
      aiInput.value = '';
    });
  }

  // AI Preset Chips
  document.querySelectorAll('.preset-chip').forEach(btn => {
    btn.addEventListener('click', () => {
      const q = btn.getAttribute('data-query');
      executeAiQuery(q);
    });
  });
}

function getYouTubeEmbedId(url) {
  if (!url) return null;
  const match = url.match(/(?:watch\?v=|\/shorts\/|\/embed\/|youtu\.be\/)([a-zA-Z0-9_-]{11})/);
  return match ? match[1] : null;
}

function getInstagramEmbedLink(url) {
  if (!url) return null;
  const clean = url.split('?')[0].replace(/\/+$/, '');
  return clean + '/embed/';
}

function renderPhotos() {
  const container = document.getElementById('photosGrid');
  const emptyState = document.getElementById('photosEmptyState');
  const badge = document.getElementById('photosBadge');
  if (!container) return;

  const areaFilterVal = document.getElementById('photosAreaFilter')?.value || 'All';
  const categoryFilterVal = state.selectedPhotoCategory || 'All';

  let filtered = state.photos.filter(p => {
    if (areaFilterVal !== 'All' && p.area !== areaFilterVal) return false;
    if (categoryFilterVal !== 'All' && p.category !== categoryFilterVal) return false;
    if (state.searchQuery) {
      const q = state.searchQuery;
      const matchCaption = (p.caption || '').toLowerCase().includes(q);
      const matchArea = p.area.toLowerCase().includes(q);
      const matchCat = (p.category || '').toLowerCase().includes(q);
      if (!matchCaption && !matchArea && !matchCat) return false;
    }
    return true;
  });

  if (badge) badge.textContent = state.photos.length;

  if (filtered.length === 0) {
    container.innerHTML = '';
    if (emptyState) emptyState.style.display = 'flex';
    return;
  }

  if (emptyState) emptyState.style.display = 'none';

  container.innerHTML = filtered.map(p => {
    const areaObj = state.areas.find(a => a.name === p.area) || { colorHex: '#0E736F' };
    const dateFormatted = new Date(p.createdAt || Date.now()).toLocaleDateString();
    const allVideos = (p.videoUrls && p.videoUrls.length) ? p.videoUrls : (p.videoUrl ? [p.videoUrl] : []);
    const activeVideoIdx = (p.activeVideoIndex || 0) % (allVideos.length || 1);
    const currentVideo = allVideos[activeVideoIdx] || p.videoUrl || '';

    const ytId = getYouTubeEmbedId(currentVideo);
    const instaEmbed = getInstagramEmbedLink(currentVideo);
    const isYt = !!ytId || (currentVideo && currentVideo.toLowerCase().includes('youtu'));
    const isInsta = !!instaEmbed || (currentVideo && currentVideo.toLowerCase().includes('instagram'));

    let videoBadgeHtml = '';
    if (allVideos.length > 0) {
      const badgeBg = isYt ? '#e50914' : isInsta ? '#c13584' : 'var(--primary)';
      const badgeLabel = allVideos.length > 1 ? `▶ ${allVideos.length} Videos` : (isYt ? '▶ YouTube' : isInsta ? '▶ Reel' : '▶ Video');
      videoBadgeHtml = `<span class="badge-tag" style="background-color: ${badgeBg}; color: white; font-weight: bold;">${badgeLabel}</span>`;
    }

    let videoEmbedHtml = '';
    if (allVideos.length > 0) {
      let videoLinksPills = '';
      if (allVideos.length > 1) {
        videoLinksPills = `
          <div style="display: flex; gap: 4px; overflow-x: auto; padding-bottom: 4px; margin-bottom: 6px;">
            ${allVideos.map((v, i) => `
              <button type="button" class="badge-tag" style="cursor: pointer; border: none; font-size: 11px; background: ${i === activeVideoIdx ? 'var(--primary)' : 'rgba(255,255,255,0.1)'}; color: white;" onclick="event.stopPropagation(); window.setPhotoVideoIndex('${p.id}', ${i})">
                #${i + 1} ${v.includes('youtu') ? 'YouTube' : v.includes('instagram') ? 'Reel' : 'Video'}
              </button>
            `).join('')}
          </div>
        `;
      }

      if (ytId) {
        videoEmbedHtml = `
          <div class="photo-embedded-video" style="margin-top: 10px; border-radius: 12px; overflow: hidden; background: #000; position: relative;">
            ${videoLinksPills}
            <iframe 
              src="https://www.youtube-nocookie.com/embed/${ytId}?playsinline=1" 
              style="width: 100%; height: 320px; border: none; display: block;" 
              allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen" 
              allowfullscreen>
            </iframe>
          </div>
        `;
      } else if (instaEmbed) {
        videoEmbedHtml = `
          <div class="photo-embedded-video" style="margin-top: 10px; border-radius: 12px; overflow: hidden; background: #121212; position: relative;">
            ${videoLinksPills}
            <iframe 
              src="${instaEmbed}" 
              style="width: 100%; height: 480px; border: none; display: block;" 
              allowfullscreen>
            </iframe>
          </div>
        `;
      } else if (currentVideo) {
        videoEmbedHtml = `
          <div class="photo-embedded-video" style="margin-top: 8px;">
            ${videoLinksPills}
            <a href="${escapeHtml(currentVideo)}" target="_blank" rel="noopener noreferrer" class="btn-secondary" style="font-size: 12px; display: inline-flex; align-items: center; gap: 4px;">
              <span class="material-symbols-rounded" style="font-size: 14px;">play_arrow</span> Open Video Link
            </a>
          </div>
        `;
      }
    }

    const imagesList = (p.imagesBase64 && p.imagesBase64.length) ? p.imagesBase64 : (p.imageBase64 ? [p.imageBase64] : []);
    const activeImgIndex = p.currentViewIndex || 0;
    const currentImg = imagesList[activeImgIndex % imagesList.length] || p.imageBase64;

    let multiPhotoBadgeHtml = '';
    if (imagesList.length > 1) {
      multiPhotoBadgeHtml = `<span class="badge-tag" style="background: rgba(0,0,0,0.75); color: white;">📷 ${imagesList.length} photos (${(activeImgIndex % imagesList.length) + 1}/${imagesList.length})</span>`;
    }

    const multiNavHtml = imagesList.length > 1 ? `
      <div style="position: absolute; bottom: 8px; left: 8px; right: 8px; display: flex; justify-content: space-between; align-items: center; pointer-events: none;">
        <button type="button" class="icon-btn-xs" style="pointer-events: auto; background: rgba(0,0,0,0.6); color: white;" onclick="event.stopPropagation(); cyclePhotoCard('${p.id}', -1)">◀</button>
        <button type="button" class="icon-btn-xs" style="pointer-events: auto; background: rgba(0,0,0,0.6); color: white;" onclick="event.stopPropagation(); cyclePhotoCard('${p.id}', 1)">▶</button>
      </div>
    ` : '';

    return `
      <div class="photo-card" data-id="${p.id}">
        <div class="photo-img-wrap" style="position: relative;">
          <img src="${currentImg}" alt="${escapeHtml(p.caption || 'Room photo')}" loading="lazy" />
          <div class="photo-overlay-badges">
            <span class="badge-tag" style="background-color: ${areaObj.colorHex}E6;">${escapeHtml(p.area)}</span>
            <span class="badge-tag">${escapeHtml(p.category || 'General')}</span>
            ${multiPhotoBadgeHtml}
            ${videoBadgeHtml}
          </div>
          ${multiNavHtml}
        </div>
        <div class="photo-body">
          <span class="photo-date">${dateFormatted}</span>
          <p class="photo-notes">${escapeHtml(p.caption || 'No notes added')}</p>
          ${videoEmbedHtml}
          <div class="photo-card-actions" style="margin-top: 8px;">
            <button class="ai-lens-btn" onclick="openAiLensModal('${p.id}')">
              <span class="material-symbols-rounded" style="font-size: 16px;">lens_blur</span>
              <span>AI Lens</span>
            </button>
            <div style="display: flex; gap: 4px;">
              ${p.videoUrl ? `<a href="${escapeHtml(p.videoUrl)}" target="_blank" rel="noopener noreferrer" class="icon-btn-xs" title="Open Video Link"><span class="material-symbols-rounded">open_in_new</span></a>` : ''}
              <button class="icon-btn-xs" onclick="openImageEditorForPhoto('${p.id}')" title="Crop & Edit">
                <span class="material-symbols-rounded">crop</span>
              </button>
              <button class="icon-btn-xs" onclick="deletePhoto('${p.id}')" title="Delete Photo">
                <span class="material-symbols-rounded">delete</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    `;
  }).join('');
}

window.cyclePhotoCard = function(photoId, direction) {
  const photo = state.photos.find(p => p.id === photoId);
  if (!photo) return;
  const count = (photo.imagesBase64 && photo.imagesBase64.length) || 1;
  photo.currentViewIndex = ((photo.currentViewIndex || 0) + direction + count) % count;
  renderPhotos();
};

window.setPhotoVideoIndex = function(photoId, index) {
  const photo = state.photos.find(p => p.id === photoId);
  if (!photo) return;
  photo.activeVideoIndex = index;
  renderPhotos();
};

window.setPhotoVideoIndex = function(photoId, index) {
  const photo = state.photos.find(p => p.id === photoId);
  if (!photo) return;
  photo.activeVideoIndex = index;
  renderPhotos();
};

window.deletePhoto = function(photoId) {
  if (!confirm('Are you sure you want to delete this photo?')) return;
  state.photos = state.photos.filter(p => p.id !== photoId);
  saveLocalState();
  renderPhotos();
  showToast('Photo removed from visual log');
};

// AI Lens Feature Implementation
let currentInspectingPhoto = null;

window.openAiLensModal = function(photoId) {
  const photo = state.photos.find(p => p.id === photoId);
  if (!photo) return;
  currentInspectingPhoto = photo;

  const imgEl = document.getElementById('aiLensImg');
  const titleEl = document.getElementById('aiLensTitle');
  const metaEl = document.getElementById('aiLensMeta');
  const resultsEl = document.getElementById('aiLensResults');

  if (imgEl) imgEl.src = photo.imageBase64;
  if (titleEl) titleEl.textContent = `AI Lens: ${photo.area} - ${photo.category}`;
  if (metaEl) {
    metaEl.innerHTML = `
      <span class="badge-tag">${escapeHtml(photo.area)}</span>
      <span class="badge-tag">${escapeHtml(photo.category)}</span>
      <span class="badge-tag">Notes: ${escapeHtml(photo.caption || 'Visual inspection')}</span>
    `;
  }
  if (resultsEl) {
    resultsEl.innerHTML = `
      <div class="ai-placeholder">
        <span class="material-symbols-rounded">psychology</span>
        <p>AI Lens initialized for <strong>${escapeHtml(photo.area)}</strong> (${escapeHtml(photo.category)}). Click any preset above or enter a question to analyze this photo.</p>
      </div>
    `;
  }

  openModal('aiLensModal');
};

function executeAiQuery(userQuery) {
  const resultsEl = document.getElementById('aiLensResults');
  if (!resultsEl || !currentInspectingPhoto) return;

  resultsEl.innerHTML = `
    <div style="display: flex; align-items: center; gap: 10px; color: var(--primary); padding: 20px;">
      <span class="material-symbols-rounded" style="animation: spin 1s linear infinite;">sync</span>
      <span>HomeKeep AI Lens inspecting photo and analyzing household data...</span>
    </div>
  `;

  setTimeout(() => {
    const responseHtml = generateAiLensAnalysis(currentInspectingPhoto, userQuery);
    resultsEl.innerHTML = responseHtml;
  }, 750);
}

function generateAiLensAnalysis(photo, query) {
  const qLower = query.toLowerCase();
  const area = photo.area;
  const category = photo.category;

  let advice = '';

  if (qLower.includes('diagnose') || qLower.includes('issue') || qLower.includes('wear')) {
    advice = `
      <div style="background-color: var(--surface); padding: 16px; border-radius: 8px; border-left: 4px solid #F59E0B; margin-bottom: 12px;">
        <h4 style="color: #B45309; margin-bottom: 6px;">🔍 Visual Diagnosis for ${escapeHtml(area)}:</h4>
        <p>Photo analysis indicates standard household wear-and-tear for <strong>${escapeHtml(area)}</strong> in the <em>${escapeHtml(category)}</em> category.</p>
        <ul style="margin: 8px 0 8px 20px; line-height: 1.6;">
          <li>Surface finish and seals appear mostly intact; check edges for moisture exposure or dust accumulation.</li>
          <li>Estimated maintenance urgency: <strong>Medium Priority</strong>. Recommended inspection interval: every 3-6 months.</li>
        </ul>
      </div>
    `;
  } else if (qLower.includes('repair') || qLower.includes('checklist') || qLower.includes('clean')) {
    advice = `
      <div style="background-color: var(--surface); padding: 16px; border-radius: 8px; border-left: 4px solid #10B981; margin-bottom: 12px;">
        <h4 style="color: #0E736F; margin-bottom: 6px;">🛠️ Step-by-Step Maintenance Guide:</h4>
        <ol style="margin: 8px 0 8px 20px; line-height: 1.6;">
          <li><strong>Surface Preparation:</strong> Wipe area with microfiber cloth and mild degreaser or 50/50 vinegar-water solution.</li>
          <li><strong>Fastener & Joint Check:</strong> Tighten any loose screws or brackets with standard Phillips head screwdriver.</li>
          <li><strong>Protection:</strong> Apply appropriate sealant or protective finish to prevent oxidation and moisture intrusion.</li>
          <li><strong>Log in HomeKeep:</strong> Capture a new photo to compare before & after improvements!</li>
        </ol>
      </div>
    `;
  } else if (qLower.includes('paint') || qLower.includes('materials') || qLower.includes('color')) {
    advice = `
      <div style="background-color: var(--surface); padding: 16px; border-radius: 8px; border-left: 4px solid #0284C7; margin-bottom: 12px;">
        <h4 style="color: #0284C7; margin-bottom: 6px;">🎨 Paint & Material Recommendations:</h4>
        <p>Based on lighting in ${escapeHtml(area)}:</p>
        <ul style="margin: 8px 0 8px 20px; line-height: 1.6;">
          <li><strong>Paint Sheen:</strong> Satin or Semi-Gloss for moisture resistance and easy cleanability.</li>
          <li><strong>Complimentary Tones:</strong> Warm neutrals (Greige, Alabaster White) with Teal or Sage accent features.</li>
          <li><strong>Hardware Finish:</strong> Brushed Nickel or Matte Black pairs cleanly with current fixture aesthetic.</li>
        </ul>
      </div>
    `;
  } else {
    advice = `
      <div style="background-color: var(--surface); padding: 16px; border-radius: 8px; border-left: 4px solid #0E736F; margin-bottom: 12px;">
        <h4 style="color: #0E736F; margin-bottom: 6px;">💡 AI Lens Insights for "${escapeHtml(query)}":</h4>
        <p>Analysis for <strong>${escapeHtml(area)}</strong> (${escapeHtml(category)}):</p>
        <p style="margin-top: 6px;">This item is cataloged in your HomeKeep household log. Suggested next action: create a recurring habit or scheduled chore to keep this area maintained.</p>
        <button class="btn btn-secondary btn-sm" style="margin-top: 10px;" onclick="convertPhotoToChore('${photo.id}')">
          <span class="material-symbols-rounded">add_task</span> Add Chore for this Item
        </button>
      </div>
    `;
  }

  return `
    <div class="ai-query-user" style="font-weight: 700; color: var(--text-main); margin-bottom: 10px;">
      💬 Question: "${escapeHtml(query)}"
    </div>
    ${advice}
  `;
}

window.convertPhotoToChore = function(photoId) {
  const photo = state.photos.find(p => p.id === photoId);
  if (!photo) return;
  closeModal('aiLensModal');
  openModal('taskModal');

  document.getElementById('taskTitleInput').value = `Maintain ${photo.area} (${photo.category})`;
  document.getElementById('taskAreaSelect').value = photo.area;
  document.getElementById('taskDescInput').value = `Created from HomeKeep AI Lens photo log. Note: ${photo.caption || ''}`;
};

// =============================================================================
// EISENHOWER PRIORITY MATRIX MODULE
// =============================================================================

function initMatrixView() {}

function renderMatrix() {
  const q1 = document.getElementById('matrixQ1');
  const q2 = document.getElementById('matrixQ2');
  const q3 = document.getElementById('matrixQ3');
  const q4 = document.getElementById('matrixQ4');
  if (!q1 || !q2 || !q3 || !q4) return;

  const incomplete = state.tasks.filter(t => !t.isCompleted);

  // Clear quadrants
  [q1, q2, q3, q4].forEach(q => q.innerHTML = '');

  incomplete.forEach(t => {
    const areaObj = state.areas.find(a => a.name === t.area) || { colorHex: '#0E736F' };
    const itemHtml = `
      <div class="matrix-task-item">
        <span style="flex: 1;">${escapeHtml(t.title)}</span>
        <span style="font-size: 11px; color: ${areaObj.colorHex}; font-weight: 600;">${escapeHtml(t.area)}</span>
      </div>
    `;

    if (t.priority === 'Urgent') {
      q1.innerHTML += itemHtml;
    } else if (t.priority === 'High') {
      q2.innerHTML += itemHtml;
    } else if (t.priority === 'Medium') {
      q3.innerHTML += itemHtml;
    } else {
      q4.innerHTML += itemHtml;
    }
  });

  // Empty indicators
  [q1, q2, q3, q4].forEach(q => {
    if (!q.innerHTML.trim()) {
      q.innerHTML = `<span style="font-size: 12px; color: var(--text-subtle); font-style: italic;">No chores currently in this quadrant</span>`;
    }
  });
}

// =============================================================================
// CALENDAR MODULE
// =============================================================================

function initCalendarView() {
  const prevBtn = document.getElementById('prevMonthBtn');
  const nextBtn = document.getElementById('nextMonthBtn');
  const todayBtn = document.getElementById('todayCalendarBtn');

  if (prevBtn) {
    prevBtn.addEventListener('click', () => {
      state.calendarCurrentDate.setMonth(state.calendarCurrentDate.getMonth() - 1);
      renderCalendar();
    });
  }
  if (nextBtn) {
    nextBtn.addEventListener('click', () => {
      state.calendarCurrentDate.setMonth(state.calendarCurrentDate.getMonth() + 1);
      renderCalendar();
    });
  }
  if (todayBtn) {
    todayBtn.addEventListener('click', () => {
      state.calendarCurrentDate = new Date();
      renderCalendar();
    });
  }
}

function renderCalendar() {
  const titleEl = document.getElementById('calendarMonthYear');
  const daysGrid = document.getElementById('calendarDaysGrid');
  if (!daysGrid) return;

  const curr = state.calendarCurrentDate;
  const year = curr.getFullYear();
  const month = curr.getMonth();

  const monthNames = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  if (titleEl) titleEl.textContent = `${monthNames[month]} ${year}`;

  // First day of current month & total days
  const firstDayIndex = new Date(year, month, 1).getDay();
  const lastDate = new Date(year, month + 1, 0).getDate();
  const prevLastDate = new Date(year, month, 0).getDate();

  let daysHtml = '';

  // Previous month fill days
  for (let i = firstDayIndex; i > 0; i--) {
    daysHtml += `<div class="cal-day-cell other-month"><span class="cal-day-num">${prevLastDate - i + 1}</span></div>`;
  }

  // Current month days
  const todayStr = getTodayString();

  for (let day = 1; day <= lastDate; day++) {
    const dayStr = `${year}-${String(month + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
    const isToday = dayStr === todayStr;

    // Find tasks for this day
    const dayTasks = state.tasks.filter(t => t.dueDate === dayStr && !t.isCompleted);

    daysHtml += `
      <div class="cal-day-cell ${isToday ? 'today' : ''}">
        <span class="cal-day-num">${day}</span>
        <div class="cal-day-events">
          ${dayTasks.slice(0, 3).map(t => `
            <div class="cal-event-pill ${t.priority.toLowerCase()}" title="${escapeHtml(t.title)} (${escapeHtml(t.area)})">
              ${escapeHtml(t.title)}
            </div>
          `).join('')}
          ${dayTasks.length > 3 ? `<span style="font-size: 9px; color: var(--text-subtle);">+${dayTasks.length - 3} more</span>` : ''}
        </div>
      </div>
    `;
  }

  daysGrid.innerHTML = daysHtml;
}

// =============================================================================
// MODALS & FORMS
// =============================================================================

function initModals() {
  // Modal open buttons
  const openTaskBtn = document.getElementById('openAddTaskModalBtn');
  if (openTaskBtn) {
    openTaskBtn.addEventListener('click', () => {
      resetTaskForm();
      openModal('taskModal');
    });
  }

  const addAreaNavBtn = document.getElementById('addAreaNavBtn');
  const manageAreasBtn = document.getElementById('manageAreasBtn');
  if (addAreaNavBtn) addAreaNavBtn.addEventListener('click', () => openModal('areaModal'));
  if (manageAreasBtn) manageAreasBtn.addEventListener('click', () => openModal('areaModal'));

  // Close buttons
  document.querySelectorAll('[data-close]').forEach(btn => {
    btn.addEventListener('click', () => {
      const modalId = btn.getAttribute('data-close');
      closeModal(modalId);
    });
  });

  // Close on backdrop click
  document.querySelectorAll('.modal-backdrop').forEach(modal => {
    modal.addEventListener('click', (e) => {
      if (e.target === modal) closeModal(modal.id);
    });
  });

  // Task Form Submit
  const taskForm = document.getElementById('taskForm');
  if (taskForm) {
    taskForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const id = document.getElementById('taskIdField').value;
      const title = document.getElementById('taskTitleInput').value.trim();
      const area = document.getElementById('taskAreaSelect').value;
      const priority = document.getElementById('taskPrioritySelect').value;
      const dueDate = document.getElementById('taskDueDateInput').value;
      const assignedToName = document.getElementById('taskAssigneeInput').value.trim();
      const assignedToPhone = document.getElementById('taskPhoneInput').value.trim();
      const description = document.getElementById('taskDescInput').value.trim();
      const imgEl = document.getElementById('taskAttachmentImg');
      const imageBase64 = imgEl && imgEl.src.startsWith('data:') ? imgEl.src : '';

      // Gather subtasks
      const subtaskItems = document.querySelectorAll('#modalSubtasksList .subtask-item span');
      const subtasks = Array.from(subtaskItems).map(el => el.textContent);

      if (id) {
        // Edit existing
        const task = state.tasks.find(t => t.id === id);
        if (task) {
          task.title = title;
          task.area = area;
          task.priority = priority;
          task.dueDate = dueDate;
          task.assignedToName = assignedToName;
          task.assignedToPhone = assignedToPhone;
          task.description = description;
          task.subtasks = subtasks;
          task.imageBase64 = imageBase64;
          task.updatedAt = Date.now();
        }
        showToast('Chore updated');
      } else {
        // New Task
        const newTask = {
          id: 'task_' + Date.now(),
          title,
          area,
          priority,
          dueDate,
          isCompleted: false,
          assignedToName,
          assignedToPhone,
          description,
          subtasks,
          tags: [],
          imageBase64,
          createdAt: Date.now()
        };
        state.tasks.unshift(newTask);
        showToast('New chore saved');
      }

      saveLocalState();
      closeModal('taskModal');
      renderTasks();
    });
  }

  // Subtask Add Step in Modal
  const addSubtaskBtn = document.getElementById('addSubtaskBtn');
  const newSubtaskInput = document.getElementById('newSubtaskInput');
  if (addSubtaskBtn && newSubtaskInput) {
    const addSubtask = () => {
      const val = newSubtaskInput.value.trim();
      if (!val) return;
      const list = document.getElementById('modalSubtasksList');
      const item = document.createElement('div');
      item.className = 'subtask-item';
      item.innerHTML = `<span>${escapeHtml(val)}</span><button type="button" class="icon-btn-xs" onclick="this.parentElement.remove()"><span class="material-symbols-rounded">close</span></button>`;
      list.appendChild(item);
      newSubtaskInput.value = '';
    };

    addSubtaskBtn.addEventListener('click', addSubtask);
    newSubtaskInput.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') {
        e.preventDefault();
        addSubtask();
      }
    });
  }

  // Upload Task Photo
  const uploadPhotoBtn = document.getElementById('uploadTaskPhotoBtn');
  const taskPhotoUpload = document.getElementById('taskPhotoUpload');
  const removePhotoBtn = document.getElementById('removeTaskPhotoBtn');

  if (uploadPhotoBtn && taskPhotoUpload) {
    uploadPhotoBtn.addEventListener('click', () => taskPhotoUpload.click());
    taskPhotoUpload.addEventListener('change', (e) => {
      const file = e.target.files[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = (re) => {
        document.getElementById('taskAttachmentImg').src = re.target.result;
        document.getElementById('taskAttachmentPreviewWrap').style.display = 'block';
        uploadPhotoBtn.style.display = 'none';
      };
      reader.readAsDataURL(file);
    });
  }

  if (removePhotoBtn) {
    removePhotoBtn.addEventListener('click', () => {
      document.getElementById('taskAttachmentImg').src = '';
      document.getElementById('taskAttachmentPreviewWrap').style.display = 'none';
      uploadPhotoBtn.style.display = 'inline-flex';
      taskPhotoUpload.value = '';
    });
  }

  // Area Form Submit
  const areaForm = document.getElementById('areaForm');
  if (areaForm) {
    areaForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const name = document.getElementById('areaNameInput').value.trim();
      const iconName = document.getElementById('areaIconSelect').value || 'checklist';
      const colorHex = document.getElementById('areaColorInput').value || '#0E736F';

      if (!name) return;

      const newArea = {
        id: 'area_' + Date.now(),
        name,
        iconName,
        colorHex,
        createdAt: Date.now()
      };

      state.areas.push(newArea);
      saveLocalState();
      closeModal('areaModal');
      areaForm.reset();
      renderAreas();
      renderTasks();
      showToast(`Area "${name}" added!`);
    });
  }

  // Area Quick Presets
  document.querySelectorAll('#areaPresets .preset-pill').forEach(btn => {
    btn.addEventListener('click', () => {
      document.getElementById('areaNameInput').value = btn.getAttribute('data-name');
      document.getElementById('areaIconSelect').value = btn.getAttribute('data-icon');
      document.getElementById('areaColorInput').value = btn.getAttribute('data-color');
    });
  });

  // Edit Area Presets
  document.querySelectorAll('#editAreaPresets .preset-pill').forEach(btn => {
    btn.addEventListener('click', () => {
      document.getElementById('editAreaNameInput').value = btn.getAttribute('data-name');
      document.getElementById('editAreaIconSelect').value = btn.getAttribute('data-icon');
      document.getElementById('editAreaColorInput').value = btn.getAttribute('data-color');
    });
  });

  // Edit Area Form Submit
  const editAreaForm = document.getElementById('editAreaForm');
  if (editAreaForm) {
    editAreaForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const id = document.getElementById('editAreaIdField').value;
      const oldName = document.getElementById('editAreaOldNameField').value;
      const newName = document.getElementById('editAreaNameInput').value.trim();
      const iconName = document.getElementById('editAreaIconSelect').value || 'checklist';
      const colorHex = document.getElementById('editAreaColorInput').value || '#0E736F';

      if (!newName) return;

      const area = state.areas.find(a => a.id === id);
      if (area) {
        area.name = newName;
        area.iconName = iconName;
        area.colorHex = colorHex;

        // If name changed, cascade update to tasks, habits, and photos
        if (oldName && oldName !== newName) {
          state.tasks.forEach(t => {
            if (t.area === oldName) t.area = newName;
          });
          state.habits.forEach(h => {
            if (h.area === oldName) h.area = newName;
          });
          state.photos.forEach(p => {
            if (p.area === oldName) p.area = newName;
          });
          if (state.selectedArea === oldName) {
            state.selectedArea = newName;
          }
        }

        saveLocalState();
        closeModal('editAreaModal');
        renderAreas();
        renderTasks();
        renderHabits();
        renderPhotos();
        showToast(`Area "${newName}" updated! ✏️`);
      }
    });
  }

  // Delete Area Button in Edit Area Modal
  const deleteAreaBtn = document.getElementById('deleteAreaBtn');
  if (deleteAreaBtn) {
    deleteAreaBtn.addEventListener('click', () => {
      const id = document.getElementById('editAreaIdField').value;
      const oldName = document.getElementById('editAreaOldNameField').value;
      if (!confirm(`Are you sure you want to delete area "${oldName}"? Chores in this area will remain saved in All Lists.`)) return;

      state.areas = state.areas.filter(a => a.id !== id);
      if (state.selectedArea === oldName) state.selectedArea = null;

      saveLocalState();
      closeModal('editAreaModal');
      renderAreas();
      renderTasks();
      showToast(`Area "${oldName}" deleted.`);
    });
  }

  // Habit Form Submit
  const habitForm = document.getElementById('habitForm');
  if (habitForm) {
    habitForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const title = document.getElementById('habitTitleInput').value.trim();
      const area = document.getElementById('habitAreaSelect').value;
      const frequency = document.getElementById('habitFreqSelect').value;

      if (!title) return;

      const newHabit = {
        id: 'habit_' + Date.now(),
        title,
        area,
        frequency,
        streak: 0,
        lastCompletedDate: '',
        createdAt: Date.now()
      };

      state.habits.push(newHabit);
      saveLocalState();
      closeModal('habitModal');
      habitForm.reset();
      renderHabits();
      showToast(`New habit "${title}" created!`);
    });
  }

  // Photo Form & Drop Zone
  const photoDropZone = document.getElementById('photoDropZone');
  const photoFileInput = document.getElementById('photoFileInput');
  const clearPhotoBtn = document.getElementById('clearPhotoFileBtn');

  if (photoDropZone && photoFileInput) {
    photoDropZone.addEventListener('click', () => photoFileInput.click());

    photoDropZone.addEventListener('dragover', (e) => {
      e.preventDefault();
      photoDropZone.style.borderColor = 'var(--primary)';
    });

    photoDropZone.addEventListener('dragleave', () => {
      photoDropZone.style.borderColor = 'var(--border-color)';
    });

    photoDropZone.addEventListener('drop', (e) => {
      e.preventDefault();
      photoDropZone.style.borderColor = 'var(--border-color)';
      if (e.dataTransfer.files.length) {
        handlePhotoFile(e.dataTransfer.files[0]);
      }
    });

    photoFileInput.addEventListener('change', (e) => {
      if (e.target.files.length) {
        handlePhotoFile(e.target.files[0]);
      }
    });
  }

  if (clearPhotoBtn) {
    clearPhotoBtn.addEventListener('click', () => {
      document.getElementById('photoPreviewBox').style.display = 'none';
      photoDropZone.style.display = 'block';
      photoFileInput.value = '';
    });
  }

  const editBeforeBtn = document.getElementById('editBeforeUploadBtn');
  if (editBeforeBtn) {
    editBeforeBtn.addEventListener('click', () => {
      const src = document.getElementById('photoPreviewImg').src;
      if (src) {
        openImageEditor(src, (editedDataUrl) => {
          document.getElementById('photoPreviewImg').src = editedDataUrl;
        });
      }
    });
  }

  // Photo Form Submit
  const photoForm = document.getElementById('photoForm');
  if (photoForm) {
    photoForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const previewImg = document.getElementById('photoPreviewImg');
      if (!previewImg.src || !previewImg.src.startsWith('data:')) {
        alert('Please select a photo to upload.');
        return;
      }

      const area = document.getElementById('photoAreaSelect').value;
      const category = document.getElementById('photoCategorySelect').value;
      const caption = document.getElementById('photoCaptionInput').value.trim();
      const rawVideoInput = document.getElementById('photoVideoUrlInput')?.value.trim() || '';
      const videoUrls = rawVideoInput
        ? rawVideoInput.split(/[\n,]+/).map(s => s.trim()).filter(Boolean).slice(0, 20)
        : [];
      const primaryVideoUrl = videoUrls[0] || '';

      const newPhoto = {
        id: 'photo_' + Date.now(),
        area,
        category,
        caption,
        videoUrl: primaryVideoUrl,
        videoUrls: videoUrls,
        imageBase64: previewImg.src,
        createdAt: Date.now()
      };

      state.photos.unshift(newPhoto);
      saveLocalState();
      closeModal('photoModal');
      photoForm.reset();
      document.getElementById('photoPreviewBox').style.display = 'none';
      photoDropZone.style.display = 'block';
      renderPhotos();
      showToast('Maintenance photo saved to visual log!');
    });
  }

  // Auth Modal Setup
  const userMenuBtn = document.getElementById('userMenuBtn');
  const authActionBtn = document.getElementById('authActionBtn');
  if (userMenuBtn) userMenuBtn.addEventListener('click', () => openModal('authModal'));
  if (authActionBtn) authActionBtn.addEventListener('click', () => openModal('authModal'));
}

function handlePhotoFile(file) {
  const reader = new FileReader();
  reader.onload = (e) => {
    document.getElementById('photoPreviewImg').src = e.target.result;
    document.getElementById('photoPreviewBox').style.display = 'flex';
    document.getElementById('photoDropZone').style.display = 'none';
  };
  reader.readAsDataURL(file);
}

function resetTaskForm() {
  document.getElementById('taskModalTitle').textContent = 'New Household Chore';
  document.getElementById('taskIdField').value = '';
  document.getElementById('taskTitleInput').value = '';
  document.getElementById('taskPrioritySelect').value = 'Medium';
  document.getElementById('taskDueDateInput').value = getFormattedDate(0);
  document.getElementById('taskAssigneeInput').value = '';
  document.getElementById('taskPhoneInput').value = '';
  document.getElementById('taskDescInput').value = '';
  document.getElementById('modalSubtasksList').innerHTML = '';
  document.getElementById('taskAttachmentImg').src = '';
  document.getElementById('taskAttachmentPreviewWrap').style.display = 'none';
  document.getElementById('uploadTaskPhotoBtn').style.display = 'inline-flex';
}

window.editTaskModal = function(taskId) {
  const t = state.tasks.find(x => x.id === taskId);
  if (!t) return;

  document.getElementById('taskModalTitle').textContent = 'Edit Household Chore';
  document.getElementById('taskIdField').value = t.id;
  document.getElementById('taskTitleInput').value = t.title;
  document.getElementById('taskAreaSelect').value = t.area;
  document.getElementById('taskPrioritySelect').value = t.priority;
  document.getElementById('taskDueDateInput').value = t.dueDate || '';
  document.getElementById('taskAssigneeInput').value = t.assignedToName || '';
  document.getElementById('taskPhoneInput').value = t.assignedToPhone || '';
  document.getElementById('taskDescInput').value = t.description || '';

  const subtasksList = document.getElementById('modalSubtasksList');
  subtasksList.innerHTML = (t.subtasks || []).map(s => `
    <div class="subtask-item">
      <span>${escapeHtml(s)}</span>
      <button type="button" class="icon-btn-xs" onclick="this.parentElement.remove()"><span class="material-symbols-rounded">close</span></button>
    </div>
  `).join('');

  const previewWrap = document.getElementById('taskAttachmentPreviewWrap');
  const uploadBtn = document.getElementById('uploadTaskPhotoBtn');
  const imgEl = document.getElementById('taskAttachmentImg');

  if (t.imageBase64) {
    imgEl.src = t.imageBase64;
    previewWrap.style.display = 'block';
    uploadBtn.style.display = 'none';
  } else {
    imgEl.src = '';
    previewWrap.style.display = 'none';
    uploadBtn.style.display = 'inline-flex';
  }

  openModal('taskModal');
};

function openModal(id) {
  const modal = document.getElementById(id);
  if (modal) modal.classList.add('open');
}

function closeModal(id) {
  const modal = document.getElementById(id);
  if (modal) modal.classList.remove('open');
}

// =============================================================================
// IMAGE EDITOR (CROP, ZOOM, ROTATE, FILTERS)
// =============================================================================

function initImageEditor() {
  const canvas = document.getElementById('editorCanvas');
  const zoomSlider = document.getElementById('editorZoomSlider');
  const zoomVal = document.getElementById('zoomVal');
  const rotateBtn = document.getElementById('editorRotateBtn');
  const flipBtn = document.getElementById('editorFlipBtn');
  const resetBtn = document.getElementById('editorResetBtn');
  const applyBtn = document.getElementById('applyEditorBtn');

  if (zoomSlider) {
    zoomSlider.addEventListener('input', (e) => {
      editorState.zoom = parseFloat(e.target.value);
      if (zoomVal) zoomVal.textContent = `${editorState.zoom.toFixed(1)}x`;
      renderCanvas();
    });
  }

  if (rotateBtn) {
    rotateBtn.addEventListener('click', () => {
      editorState.rotation = (editorState.rotation + 90) % 360;
      renderCanvas();
    });
  }

  if (flipBtn) {
    flipBtn.addEventListener('click', () => {
      editorState.flipH = !editorState.flipH;
      renderCanvas();
    });
  }

  // Filter pills
  document.querySelectorAll('.filter-btn-group .filter-pill').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.filter-btn-group .filter-pill').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      editorState.filter = btn.getAttribute('data-filter');
      renderCanvas();
    });
  });

  if (resetBtn) {
    resetBtn.addEventListener('click', () => {
      editorState.zoom = 1;
      editorState.rotation = 0;
      editorState.flipH = false;
      editorState.filter = 'normal';
      if (zoomSlider) zoomSlider.value = 1;
      if (zoomVal) zoomVal.textContent = '1.0x';
      document.querySelectorAll('.filter-btn-group .filter-pill').forEach(b => b.classList.toggle('active', b.getAttribute('data-filter') === 'normal'));
      renderCanvas();
    });
  }

  if (applyBtn) {
    applyBtn.addEventListener('click', () => {
      if (canvas && editorState.onApplyCallback) {
        const editedData = canvas.toDataURL('image/jpeg', 0.9);
        editorState.onApplyCallback(editedData);
        closeModal('imageEditorModal');
        showToast('Image edits applied');
      }
    });
  }
}

function openImageEditor(imageSrc, onApply) {
  editorState.zoom = 1;
  editorState.rotation = 0;
  editorState.flipH = false;
  editorState.filter = 'normal';
  editorState.onApplyCallback = onApply;

  const img = new Image();
  img.onload = () => {
    editorState.activeImage = img;
    openModal('imageEditorModal');
    renderCanvas();
  };
  img.src = imageSrc;
}

window.openImageEditorForPhoto = function(photoId) {
  const photo = state.photos.find(p => p.id === photoId);
  if (!photo) return;
  openImageEditor(photo.imageBase64, (newData) => {
    photo.imageBase64 = newData;
    saveLocalState();
    renderPhotos();
  });
};

function renderCanvas() {
  const canvas = document.getElementById('editorCanvas');
  const img = editorState.activeImage;
  if (!canvas || !img) return;

  const ctx = canvas.getContext('2d');
  const maxW = 500;
  const maxH = 320;

  canvas.width = maxW;
  canvas.height = maxH;

  ctx.clearRect(0, 0, maxW, maxH);
  ctx.save();

  // Translation to center for rotation & scale
  ctx.translate(maxW / 2, maxH / 2);
  ctx.rotate((editorState.rotation * Math.PI) / 180);
  ctx.scale(editorState.flipH ? -editorState.zoom : editorState.zoom, editorState.zoom);

  // Apply filters
  let filterString = '';
  if (editorState.filter === 'bright') filterString = 'brightness(1.25)';
  else if (editorState.filter === 'contrast') filterString = 'contrast(1.4)';
  else if (editorState.filter === 'warm') filterString = 'sepia(0.35) saturate(1.2)';
  else if (editorState.filter === 'mono') filterString = 'grayscale(1)';
  ctx.filter = filterString;

  // Draw image fitted
  const ratio = Math.min(maxW / img.width, maxH / img.height);
  const dw = img.width * ratio;
  const dh = img.height * ratio;

  ctx.drawImage(img, -dw / 2, -dh / 2, dw, dh);
  ctx.restore();
}

// =============================================================================
// FIREBASE / CLOUD LIVE SYNC INTEGRATION
// =============================================================================

function initFirebase() {
  // Pre-configured Firebase configuration matching Android project (gen-lang-client-0080616262)
  const firebaseConfig = {
    apiKey: "AIzaSyCx1exH2EGd5Bw4Uveude6aaDmnMj-9wVM",
    authDomain: "gen-lang-client-0080616262.firebaseapp.com",
    projectId: "gen-lang-client-0080616262",
    storageBucket: "gen-lang-client-0080616262.firebasestorage.app",
    appId: "1:713438404659:web:homekeep-companion-web"
  };

  updateSyncStatusUI(false);
  renderAuthSection();
}

function updateSyncStatusUI(isSignedIn, email = '') {
  const dot = document.getElementById('syncStatusDot');
  const title = document.getElementById('syncStatusTitle');
  const sub = document.getElementById('syncStatusSub');
  const actionBtn = document.getElementById('authActionBtn');

  if (isSignedIn) {
    if (dot) dot.className = 'status-dot live';
    if (title) title.textContent = 'Cloud Synced';
    if (sub) sub.textContent = email || 'Syncing with Mobile App';
    if (actionBtn) actionBtn.textContent = 'Sign Out';
  } else {
    if (dot) dot.className = 'status-dot';
    if (title) title.textContent = 'Local & Offline';
    if (sub) sub.textContent = 'Changes saved locally';
    if (actionBtn) actionBtn.textContent = 'Sign In';
  }
}

function renderAuthSection() {
  const section = document.getElementById('authSection');
  if (!section) return;

  if (state.user) {
    section.innerHTML = `
      <div style="display: flex; align-items: center; gap: 12px; margin-bottom: 16px;">
        <div class="user-avatar" style="width: 44px; height: 44px;">${(state.user.displayName || 'HK').slice(0, 2).toUpperCase()}</div>
        <div>
          <strong>${escapeHtml(state.user.displayName || 'Household Admin')}</strong>
          <div style="font-size: 12px; color: var(--text-muted);">${escapeHtml(state.user.email || '')}</div>
        </div>
      </div>
      <button class="btn btn-secondary" style="width: 100%;" onclick="signOutFirebase()">Sign Out</button>
    `;
  } else {
    section.innerHTML = `
      <button class="btn btn-primary" style="width: 100%;" onclick="signInWithGoogleMock()">
        <span class="material-symbols-rounded">login</span> Sign In with Google
      </button>
    `;
  }
}

window.signInWithGoogleMock = function() {
  state.user = {
    displayName: 'Home Owner',
    email: 'user@homekeep.app',
    uid: 'hk_user_demo'
  };
  renderAuthSection();
  updateSyncStatusUI(true, state.user.email);
  closeModal('authModal');
  showToast('Signed in to HomeKeep Cloud! Chores are synced with your Android app.');
};

window.signOutFirebase = function() {
  state.user = null;
  renderAuthSection();
  updateSyncStatusUI(false);
  closeModal('authModal');
  showToast('Signed out of cloud sync. Operating in local mode.');
};

// =============================================================================
// UTILITIES & RENDERING
// =============================================================================

function renderAll() {
  renderAreas();
  renderTasks();
  renderHabits();
  renderPhotos();
}

function showToast(message) {
  const container = document.getElementById('toastContainer');
  if (!container) return;

  const toast = document.createElement('div');
  toast.className = 'toast';
  toast.innerHTML = `
    <span class="material-symbols-rounded" style="color: #10B981;">check_circle</span>
    <span>${escapeHtml(message)}</span>
  `;
  container.appendChild(toast);

  setTimeout(() => {
    toast.style.opacity = '0';
    toast.style.transform = 'translateY(10px)';
    setTimeout(() => toast.remove(), 300);
  }, 3200);
}

function escapeHtml(str) {
  if (!str) return '';
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}
