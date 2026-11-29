# HomeKeep Companion Web Application

A responsive, modern web application for **HomeKeep**, providing full desktop and mobile web access to your household tasks, habits, room photos with AI Lens, and priority matrix—working alongside your HomeKeep Android app just like Flipkart operates seamlessly across web and mobile.

---

## 🌟 Key Features

1. **Chores & Household Tasks:**
   - Organize tasks by room / house area (*Living Room, Kitchen, Bedroom, Bathroom, Garden, Garage, Patio, Office, etc.*).
   - Filter by Smart Lists (*All Chores, Today, Next 7 Days, High Priority, Completed*).
   - Priority badges (*Urgent, High, Medium, Low*) and due dates with overdue alerts.
   - Subtasks checklist with interactive steps.
   - WhatsApp & SMS reminder launcher: send pre-formatted assignment messages directly to assignee phone numbers.

2. **House Areas & Custom Lists:**
   - Create custom areas with icons and colors (e.g., *Patio, Home Office, Nursery, Backyard, Attic, Laundry*).
   - Instant filtering across tasks and photos.

3. **Home Visual Log & AI Lens:**
   - Capture, upload, and organize maintenance and room photos.
   - Categorize by *Maintenance, Renovation, Before & After, Decor, Warranty, Inventory*.
   - **AI Lens:** Smart visual inspection that provides diagnosis, step-by-step repair guides, paint/material suggestions, and preventive maintenance tasks.
   - **Photo Editor:** Built-in crop, zoom (1x to 3x), 90° rotation, horizontal flip, and color filters (*Bright, Contrast, Warm, Monochromatic*).

4. **Daily Habits Tracker:**
   - Track daily & weekly cleaning/maintenance routines with streak counters (🔥).

5. **Eisenhower Priority Matrix & Calendar:**
   - 4-quadrant urgency vs. importance matrix (*Do First, Schedule, Delegate, Backlog*).
   - Full monthly calendar view of scheduled maintenance deadlines.

6. **Cross-Platform Android Companion:**
   - Direct download link to `HomeKeep.apk` included in the website navigation.
   - Ready for Firebase Firestore sync to share data between your web browser and your Android phone.

---

## 🚀 How to Run the Website

### Option 1: Open Directly in Any Browser
No server required! Simply double-click `index.html` inside the `web/` folder (or open it with Chrome, Firefox, Edge, or Safari).
All data is preserved locally in your browser's `localStorage`.

### Option 2: Run with a Local Web Server
If you have Python or Node.js installed:
```bash
# Using Python
cd web
python3 -m http.server 8000
# Open http://localhost:8000 in your browser

# Or using Node.js / npx
npx serve web
```

---

## ☁️ Deployment (Host for Free)

### Deploy to Firebase Hosting:
Since your project already has Firebase configured (`gen-lang-client-0080616262`):
```bash
firebase deploy --only hosting
```
Your website will be live at `https://gen-lang-client-0080616262.web.app`!

### Deploy to GitHub Pages / Vercel / Netlify:
- **GitHub Pages:** Push to GitHub and enable GitHub Pages on the `/web` folder or root.
- **Vercel / Netlify:** Drag-and-drop the `web` folder to [vercel.com](https://vercel.com) or [netlify.com](https://netlify.com) for instant global SSL hosting.
