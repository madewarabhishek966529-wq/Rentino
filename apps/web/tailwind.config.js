/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        ink: '#111827',
        navy: '#14213D',
        teal: '#13B8A6',
        warm: '#F7F8FA',
        surface: '#FFFFFF',
        muted: '#667085',
        error: '#D92D20',
        success: '#16803C',
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
}