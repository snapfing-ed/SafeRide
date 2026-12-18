// Mirrors the backend rules in RegisterRequest and VehicleRequest.
export function normalizePhone(raw: string): string {
  return raw.replace(/[\s()-]/g, '');
}

export function isValidPhone(raw: string): boolean {
  return /^\+?[0-9]{9,15}$/.test(normalizePhone(raw));
}

export function isValidEmail(raw: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(raw.trim());
}

export function passwordProblem(password: string): string | null {
  if (password.length < 8) return 'Use at least 8 characters.';
  if (!/[a-z]/.test(password) || !/[A-Z]/.test(password) || !/\d/.test(password)) {
    return 'Include an uppercase letter, a lowercase letter and a number.';
  }
  return null;
}

export function isValidVehicleYear(year: number): boolean {
  return Number.isInteger(year) && year >= 1980 && year <= new Date().getFullYear() + 1;
}