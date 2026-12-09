export function exportToCsv<T extends Record<string, any>>(
  filename: string,
  rows: T[],
  headers: { key: keyof T; label: string }[]
) {
  if (!rows || !rows.length) {
    alert('Không có dữ liệu để xuất!');
    return;
  }

  const separator = ',';
  const csvContent = [
    // Header row
    headers.map((h) => `"${String(h.label).replace(/"/g, '""')}"`).join(separator),
    // Data rows
    ...rows.map((row) =>
      headers
        .map((h) => {
          const val = row[h.key];
          if (val === null || val === undefined) return '""';
          if (typeof val === 'object') return `"${JSON.stringify(val).replace(/"/g, '""')}"`;
          return `"${String(val).replace(/"/g, '""')}"`;
        })
        .join(separator)
    ),
  ].join('\r\n');

  // Add UTF-8 BOM so Excel opens Vietnamese characters correctly
  const blob = new Blob(['\uFEFF' + csvContent], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.setAttribute('href', url);
  link.setAttribute('download', `${filename}_${new Date().toISOString().slice(0, 10)}.csv`);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

