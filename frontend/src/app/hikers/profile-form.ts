// SEG3102 Project. Haojian Wang, 300411829
// The profile form used by both the Register page and the Profile page.

import { HikerDetails, HikerProfile, SkillLevel } from './hiker.models';

// One field per input on the page.
export interface ProfileForm {
  name: string;
  email: string;
  phone: string;
  homeAddress: string;
  dateOfBirth: string; // 'YYYY-MM-DD', from <input type="date">
  emergencyName: string;
  emergencyPhone: string;
  skillLevel: SkillLevel;
}

export function emptyProfileForm(): ProfileForm {
  return {
    name: '',
    email: '',
    phone: '',
    homeAddress: '',
    dateOfBirth: '',
    emergencyName: '',
    emergencyPhone: '',
    skillLevel: 'BEGINNER',
  };
}

// Fills the form with a hiker loaded from the backend.
export function toProfileForm(hiker: HikerDetails): ProfileForm {
  return {
    name: hiker.name,
    email: hiker.email,
    phone: hiker.phone,
    homeAddress: hiker.homeAddress,
    dateOfBirth: hiker.dateOfBirth,
    emergencyName: hiker.emergencyContact.name,
    emergencyPhone: hiker.emergencyContact.phone,
    skillLevel: hiker.skillLevel,
  };
}

// Turns the form into the JSON the backend expects.
export function toProfile(form: ProfileForm): HikerProfile {
  return {
    name: form.name.trim(),
    email: form.email.trim(),
    phone: form.phone.trim(),
    homeAddress: form.homeAddress.trim(),
    dateOfBirth: form.dateOfBirth,
    emergencyContact: {
      name: form.emergencyName.trim(),
      phone: form.emergencyPhone.trim(),
    },
    skillLevel: form.skillLevel,
  };
}

// Checks the form before sending it. Returns the list of problems (empty if the form is OK).
export function profileProblems(form: ProfileForm, today: Date): string[] {
  const problems: string[] = [];
  if (form.name.trim() === '') {
    problems.push('Enter your name.');
  }
  if (!form.email.includes('@')) {
    problems.push('Enter a valid email address.');
  }
  if (form.phone.trim() === '') {
    problems.push('Enter your phone number.');
  }
  if (form.homeAddress.trim() === '') {
    problems.push('Enter your home address.');
  }
  if (form.dateOfBirth === '') {
    problems.push('Enter your date of birth.');
  } else if (form.dateOfBirth > dateText(today)) {
    problems.push('The date of birth cannot be in the future.');
  }
  if (form.emergencyName.trim() === '' || form.emergencyPhone.trim() === '') {
    problems.push('Enter the name and phone number of an emergency contact.');
  }
  return problems;
}

// Age in full years on the given day. dateOfBirth is 'YYYY-MM-DD'.
export function ageOn(dateOfBirth: string, today: Date): number {
  const parts = dateOfBirth.split('-');
  const year = Number(parts[0]);
  const month = Number(parts[1]);
  const day = Number(parts[2]);

  let age = today.getFullYear() - year;
  const todayMonth = today.getMonth() + 1; // getMonth() starts at 0
  if (todayMonth < month || (todayMonth === month && today.getDate() < day)) {
    age = age - 1; // birthday not reached yet this year
  }
  return age;
}

// A date as 'YYYY-MM-DD' in the browser's time zone.
export function dateText(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return year + '-' + month + '-' + day;
}
