import { Link, Outlet } from 'react-router-dom'
import Icon from './Icon'
import './auth.css'

const features = [
  ['scan', 'Scan Food', 'Labels'],
  ['search', 'Check', 'Ingredients'],
  ['shield', 'Know Your', 'Allergens'],
  ['pulse', 'Live Healthier'],
]

function BrandMark() {
  return (
    <svg className="auth-brand-mark" viewBox="0 0 112 112" aria-hidden="true">
      <defs>
        <linearGradient id="auth-shield-green" x2=".6" y2="1">
          <stop stopColor="#32ab4c" /><stop offset="1" stopColor="#075632" />
        </linearGradient>
        <linearGradient id="auth-leaf-green" x2=".8" y2="1">
          <stop stopColor="#a0e453" /><stop offset="1" stopColor="#43b538" />
        </linearGradient>
      </defs>
      <path d="M54 13c13 12 28 16 46 18v18c0 29-17 49-46 60C25 98 8 78 8 49V31c19-3 34-7 46-18Z" fill="#4aaa55" />
      <path d="M54 19c12 11 25 15 40 17v13c0 25-15 44-40 54-25-10-40-29-40-54V36c16-2 29-6 40-17Z" fill="url(#auth-shield-green)" stroke="#edfff1" strokeWidth="3" />
      <path d="M55 39C56 16 74 6 109 7 104 31 85 48 56 46Z" fill="url(#auth-leaf-green)" stroke="#f1fff1" strokeWidth="2" />
      <path d="M57 44c11-15 21-21 39-28" stroke="#f1fff1" fill="none" strokeWidth="2" />
      <path d="M48 44h12v15h15v12H60v15H48V71H33V59h15Z" fill="#fff" stroke="#fff" strokeWidth="2" strokeLinejoin="round" />
    </svg>
  )
}

export default function AuthLayout() {
  return (
    <main className="auth-workspace">
      <section className="auth-showcase" aria-label="About FoodMed">
        <div className="auth-copy">
          <Link className="auth-brand" to="/login" aria-label="FoodMed login">
            <BrandMark />
            <span>
              <strong>Food<span>Med</span></strong>
              <span className="auth-tagline">Eat Safe. Live Healthy.</span>
            </span>
          </Link>
          <div className="auth-introduction">
            <h2>Smart Food Allergy<br />Detection &amp; Ingredient<br />Risk Analysis</h2>
            <p>Scan <span>•</span> Analyze <span>•</span> Stay Safe</p>
            <ul className="auth-features">
              {features.map(([icon, first, second]) => (
                <li key={icon}>
                  <span className="auth-feature-icon"><Icon name={icon} /></span>
                  <span>{first}{second && <><br />{second}</>}</span>
                </li>
              ))}
            </ul>
          </div>
        </div>
        <img className="auth-art" src="/auth-food-label.png" alt="" />
        <svg className="auth-ribbon" viewBox="0 0 145 1000" preserveAspectRatio="none" aria-hidden="true">
          <path d="M139-35C40 155 27 334 88 540c52 170 45 320-65 495" fill="none" stroke="#59bf4e" strokeWidth="20" />
        </svg>
        <span className="auth-leaf auth-leaf-left" aria-hidden="true" />
        <span className="auth-plus" aria-hidden="true">+</span>
      </section>
      <div className="auth-form-panel">
        <span className="auth-leaf auth-leaf-top" aria-hidden="true" />
        <span className="auth-leaf auth-leaf-bottom" aria-hidden="true" />
        <Outlet />
      </div>
    </main>
  )
}
