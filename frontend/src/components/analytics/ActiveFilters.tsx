import { formatCategory } from "../../utils/format";

interface ActiveFiltersProps {
    category: string | null;
    store: string | null;
    onClearCategory: () => void;
    onClearStore: () => void;
    onClearAll: () => void;
}

export default function ActiveFilters({
    category,
    store,
    onClearCategory,
    onClearStore,
    onClearAll,
}: ActiveFiltersProps) {

    if (!category && !store) {
        return null;
    }

    return (
        <div className="mb-6 flex max-w-5xl flex-wrap items-center gap-2 text-sm">
            <span className="text-gray-500">
                Showing only
            </span>

            {category && (
                <FilterChip
                    label="Category"
                    value={formatCategory(category)}
                    onRemove={onClearCategory}
                />
            )}

            {store && (
                <FilterChip
                    label="Store"
                    value={store}
                    onRemove={onClearStore}
                />
            )}

            {category && store && (
                <button
                    type="button"
                    onClick={onClearAll}
                    className="rounded-full px-2 py-1 font-medium text-indigo-700 hover:bg-indigo-50"
                >
                    Clear all
                </button>
            )}
        </div>
    );
}

function FilterChip({
    label,
    value,
    onRemove,
}: {
    label: string;
    value: string;
    onRemove: () => void;
}) {
    return (
        <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 py-1 pr-1 pl-3 text-indigo-900">
            <span className="text-indigo-600">
                {label}:
            </span>

            <span className="font-medium">
                {value}
            </span>

            <button
                type="button"
                onClick={onRemove}
                aria-label={`Remove ${label.toLowerCase()} filter ${value}`}
                className="ml-0.5 flex size-6 items-center justify-center rounded-full text-indigo-600 hover:bg-indigo-100 hover:text-indigo-900"
            >
                ×
            </button>
        </span>
    );
}
