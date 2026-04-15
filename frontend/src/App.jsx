import React from 'react';
import AppRouter from './app/router';
import AppErrorBoundary from './components/common/AppErrorBoundary';

export default function App() {
  return (
    <AppErrorBoundary>
      <AppRouter />
    </AppErrorBoundary>
  );
}
