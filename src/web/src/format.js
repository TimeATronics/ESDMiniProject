const moneyFormatter = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
  maximumFractionDigits: 2
});

export function money(value) {
  return moneyFormatter.format(Number(value || 0));
}

export function date(value) {
  if (!value) return "-";
  return new Date(`${value}T00:00:00`).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric"
  });
}

export function dateTime(value) {
  if (!value) return "-";
  return new Date(value).toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit"
  });
}

export function errorText(error) {
  if (error && error.fieldErrors) {
    const first = Object.values(error.fieldErrors)[0];
    if (first) return first;
  }
  return (error && error.message) || "Something went wrong.";
}
