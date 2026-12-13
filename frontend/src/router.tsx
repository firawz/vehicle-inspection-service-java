import { createBrowserRouter, Navigate } from 'react-router'

// The form page replaces this element in task FE.5.
function FormScreen() {
  return <h1>Form Inspeksi</h1>
}

export const router = createBrowserRouter([
  { path: '/', element: <Navigate to="/inspections/new" replace /> },
  { path: '/inspections', element: <Navigate to="/inspections/new" replace /> },
  { path: '/inspections/new', element: <FormScreen /> },
  { path: '/inspections/:id', element: <FormScreen /> },
])
