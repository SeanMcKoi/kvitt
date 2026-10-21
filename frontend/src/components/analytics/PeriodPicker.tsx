import { PERIOD_PRESETS } from "../../utils/period";
import type { PeriodPreset } from "../../utils/period";

interface PeriodPickerProps {
    preset: PeriodPreset;
    customFrom: string;
    customTo: string;
    today: string;
    onPresetChange: (preset: PeriodPreset) => void;
    onCustomChange: (from: string, to: string) => void;
}

export default function PeriodPicker({
    preset,
    customFrom,
    customTo,
    today,
    onPresetChange,
    onCustomChange,
}: PeriodPickerProps) {

    return (
        <div className="flex min-w-0 flex-col gap-3 lg:items-end">

            <select
                aria-label="Period"
                value={preset}
                onChange={(event) => onPresetChange(event.target.value as PeriodPreset)}
                className="w-fit rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
            >
                {PERIOD_PRESETS.map((option) => (
                    <option
                        key={option.value}
                        value={option.value}
                    >
                        {option.label}
                    </option>
                ))}
            </select>

            {preset === "custom" && (
                <div className="flex flex-wrap items-center gap-2 text-sm">
                    <label className="flex items-center gap-2 text-gray-600">
                        From
                        <input
                            type="date"
                            value={customFrom}
                            max={customTo || today}
                            onChange={(event) => onCustomChange(event.target.value, customTo)}
                            className="rounded-lg border border-gray-300 px-2 py-1 text-gray-900 focus:border-indigo-500 focus:outline-none"
                        />
                    </label>

                    <label className="flex items-center gap-2 text-gray-600">
                        To
                        <input
                            type="date"
                            value={customTo}
                            min={customFrom || undefined}
                            max={today}
                            onChange={(event) => onCustomChange(customFrom, event.target.value)}
                            className="rounded-lg border border-gray-300 px-2 py-1 text-gray-900 focus:border-indigo-500 focus:outline-none"
                        />
                    </label>
                </div>
            )}

        </div>
    );
}
