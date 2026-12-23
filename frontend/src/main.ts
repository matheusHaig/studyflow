import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';

// Enable :active feedback on touch controls in Safari.
document.addEventListener('touchstart', () => {}, { passive: true });

bootstrapApplication(App, appConfig)
  .catch((err) => console.error(err));
