import {
  ArcElement,
  BarElement,
  CategoryScale,
  Chart as ChartJS,
  Filler,
  Legend,
  LineElement,
  LinearScale,
  PointElement,
  Tooltip
} from 'chart.js';

ChartJS.register(CategoryScale, LinearScale, BarElement, ArcElement, PointElement, LineElement, Tooltip, Legend, Filler);

export const CHART_COLORS = {
  primary: '#1d4ed8',
  secondary: '#0f766e',
  accent: '#f59e0b',
  slate: '#475569',
  danger: '#dc2626',
  success: '#16a34a',
  rose: '#e11d48',
  sky: '#0284c7'
};

export const defaultBarOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { position: 'top' },
    title:  { display: true }
  }
};

export const defaultLineOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: { legend: { position: 'top' } },
  scales: { y: { beginAtZero: true } }
};
