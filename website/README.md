# TCP Monitor project showcase

This React/Vite website is kept in its own folder and does not change the Java
Swing application in the parent directory.

## Run locally

```powershell
cd C:\Users\Administrator\cnAAT\website
npm.cmd install
npm.cmd run dev
```

Open the local URL printed by Vite. To create and preview the production build:

```powershell
npm.cmd run build
npm.cmd run preview
```

## Add real screenshots

Put `server-dashboard.png`, `client-window.png`, and/or `traffic-chart.png` in
`src\assets\screenshots\`. The gallery replaces each corresponding placeholder
automatically. Until then, its preview data is explicitly illustrative and is
not connected to the Java server.
