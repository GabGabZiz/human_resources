"use client";

// DataTable is like a spreadsheet template:
// - columns define the "column headers + how to render each cell"
// - rows is just the array of data
// Analogy: columns = the mold, rows = the clay poured into it

export interface Column<T> {
  key: string;
  header: string;
  render?: (row: T, index: number) => React.ReactNode;
  width?: string;
}

interface DataTableProps<T> {
  columns: Column<T>[];
  rows: T[];
  keyField: keyof T;
  emptyMessage?: string;
}

export default function DataTable<T>({
  columns,
  rows,
  keyField,
  emptyMessage = "No hay datos disponibles.",
}: DataTableProps<T>) {
  return (
    <div className="w-full overflow-x-auto rounded-2xl border border-gray-100 bg-white shadow-sm">
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b border-gray-100">
            {/* Row number column */}
            <th className="text-left px-5 py-3.5 text-xs font-semibold text-gray-400 uppercase tracking-wider w-10">
              Nro.
            </th>
            {columns.map((col) => (
              <th
                key={col.key}
                style={{ width: col.width }}
                className="text-left px-4 py-3.5 text-xs font-semibold text-gray-400 uppercase tracking-wider"
              >
                {col.header}
              </th>
            ))}
            {/* Actions column placeholder */}
            <th className="text-right px-5 py-3.5 text-xs font-semibold text-gray-400 uppercase tracking-wider">
              Acciones
            </th>
          </tr>
        </thead>
        <tbody>
          {rows.length === 0 ? (
            <tr>
              <td
                colSpan={columns.length + 2}
                className="text-center py-12 text-gray-400 text-sm"
              >
                {emptyMessage}
              </td>
            </tr>
          ) : (
            rows.map((row, index) => (
              <tr
                key={String(row[keyField])}
                className="border-b border-gray-50 hover:bg-purple-50/30 transition-colors duration-150"
              >
                {/* Row number */}
                <td className="px-5 py-3.5 text-gray-400 font-medium text-xs">
                  {index + 1}.
                </td>
                {columns.map((col) => (
                  <td key={col.key} className="px-4 py-3.5 text-gray-700">
                    {col.render
                      ? col.render(row, index)
                      : String((row as Record<string, unknown>)[col.key] ?? "")}
                  </td>
                ))}
                {/* Actions slot — parent fills this via a "actions" column */}
                <td className="px-5 py-3.5 text-right">
                  {/* Rendered via columns if key === "__actions__" */}
                </td>
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}
