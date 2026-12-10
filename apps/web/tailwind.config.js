/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        cream: '#FAFAF0',
        navy: '#1E293B',
        blue: '#3B82F6',
        red: '#EF4444',
        muted: '#64748B',
        surface: '#F8FAFC',
        ink: '#1E293B',
        teal: '#10B981',
        error: '#EF4444',
        success: '#10B981',
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
}