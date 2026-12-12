/** @type {import('tailwindcss').Config} */
module.exports = {
  darkMode: 'class',
  content: [
    './app/**/*.{js,jsx,ts,tsx}',
    './components/**/*.{js,jsx,ts,tsx}',
  ],
  presets: [require('nativewind/preset')],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Poppins_400Regular'],
        poppins: ['Poppins_400Regular'],
        'poppins-medium': ['Poppins_500Medium'],
        'poppins-semibold': ['Poppins_600SemiBold'],
        'poppins-bold': ['Poppins_700Bold'],
      },
      colors: {
        brand: {
          black: '#0A0A0A',
          surface: '#F4F4F5',
          card: '#FFFFFF',
          border: '#E4E4E7',
          muted: '#71717A',
        },
        surface: {
          light: '#F4F4F5',
          card: '#FFFFFF',
        },
        ink: {
          primary: '#09090B',
          secondary: '#71717A',
        },
        line: {
          subtle: '#E4E4E7',
        },
      },
    },
  },
  plugins: [],
};
