let measurementContext

function getMeasurementContext() {
  if (!measurementContext) {
    const canvas = document.createElement("canvas")
    measurementContext = canvas.getContext("2d")
  }
  measurementContext.font = '14px "Helvetica Neue", Helvetica, "PingFang SC", "Microsoft YaHei", Arial, sans-serif'
  return measurementContext
}

function textWidth(value) {
  const text = value === null || value === undefined || value === "" ? "-" : String(value)
  return Math.ceil(getMeasurementContext().measureText(text).width)
}

/**
 * Fits content columns to the table width. Every column receives the same
 * additional whitespace after its longest visible value has been measured.
 */
export function calculateTableColumnWidths(rows, columns, tableWidth, fixedWidth) {
  const contentWidth = Math.max(0, Math.floor(tableWidth) - fixedWidth)
  const naturalWidths = columns.map(column => {
    let longest = textWidth(column.label)
    rows.forEach(row => {
      longest = Math.max(longest, textWidth(row[column.prop]))
    })
    return Math.max(column.minWidth || 0, longest)
  })

  const naturalTotal = naturalWidths.reduce((total, width) => total + width, 0)
  const extraPerColumn = Math.max(0, contentWidth - naturalTotal) / columns.length
  const widths = {}
  let assignedWidth = 0

  columns.forEach((column, index) => {
    const isLast = index === columns.length - 1
    const width = isLast && contentWidth >= naturalTotal
      ? contentWidth - assignedWidth
      : Math.ceil(naturalWidths[index] + extraPerColumn)
    widths[column.prop] = width
    assignedWidth += width
  })

  return widths
}
