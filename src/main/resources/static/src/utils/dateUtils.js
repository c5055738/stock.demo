export function formatDateInput(date) {
  return date.toISOString().slice(0, 10);
}

export function subtractYears(dateValue, years) {
  const date = new Date(`${dateValue}T00:00:00`);
  date.setFullYear(date.getFullYear() - years);
  return formatDateInput(date);
}

export function subtractRange(date, range) {
  const nextDate = new Date(date);

  switch (range) {
    case "1D":
      nextDate.setDate(nextDate.getDate() - 1);
      return nextDate;
    case "5D":
      nextDate.setDate(nextDate.getDate() - 5);
      return nextDate;
    case "1M":
      nextDate.setMonth(nextDate.getMonth() - 1);
      return nextDate;
    case "6M":
      nextDate.setMonth(nextDate.getMonth() - 6);
      return nextDate;
    case "1Y":
      nextDate.setFullYear(nextDate.getFullYear() - 1);
      return nextDate;
    case "5Y":
      nextDate.setFullYear(nextDate.getFullYear() - 5);
      return nextDate;
    default:
      return null;
  }
}
