import { createBrowserRouter, Navigate } from 'react-router'
import { InspectionFormPage } from './pages/InspectionFormPage'
import { NotFound } from './pages/NotFound'

export const router = createBrowserRouter([
  { path: '/', element: <Navigate to="/inspections/new" replace /> },
  { path: '/inspections', element: <Navigate to="/inspections/new" replace /> },
  // Serves /inspections/new too (the id "new" is an unsaved inspection).
  { path: '/inspections/:id', element: <InspectionFormPage /> },
  { path: '*', element: <NotFound /> },
])
