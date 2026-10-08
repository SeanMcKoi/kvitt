import { useRef, useState } from "react";
import heic2any from "heic2any";

import { uploadReceipt } from "../../services/receiptService";
import type { Receipt } from "../../types/receipt";

interface ReceiptUploadProps {
    userId: number;
    token: string;
    onReceiptProcessed: (receipt: Receipt) => void;
}

export default function ReceiptUpload({
                                          userId,
                                          token,
                                          onReceiptProcessed,
                                      }: ReceiptUploadProps) {
    const [selectedFile, setSelectedFile] = useState<File | null>(null);
    const [isUploading, setIsUploading] = useState(false);
    const [statusMessage, setStatusMessage] = useState<string>("");

    const fileInputRef = useRef<HTMLInputElement>(null);

    const handleFileChange = (
        event: React.ChangeEvent<HTMLInputElement>
    ) => {
        const file = event.target.files?.[0] ?? null;
        setSelectedFile(file);
    };

    const processImageFile = async (file: File): Promise<File> => {
        const isHeic =
            file.name.toLowerCase().endsWith(".heic") ||
            file.type === "image/heic" ||
            file.type === "image/heif";

        if (!isHeic) {
            return file;
        }

        setStatusMessage(
            "Converting iPhone HEIC image to JPG..."
        );

        const convertedBlob = await heic2any({
            blob: file,
            toType: "image/jpeg",
            quality: 0.9,
        });

        const singleBlob = Array.isArray(convertedBlob)
            ? convertedBlob[0]
            : convertedBlob;

        return new File(
            [singleBlob],
            file.name.replace(
                /\.(heic|heif)$/i,
                ".jpg"
            ),
            {
                type: "image/jpeg",
            }
        );
    };

    const handleSubmit = async (
        event: React.FormEvent<HTMLFormElement>
    ) => {
        event.preventDefault();

        if (!selectedFile) {
            alert("Please select an image file.");
            return;
        }

        setIsUploading(true);

        try {
            const fileToUpload =
                await processImageFile(selectedFile);

            setStatusMessage(
                "Processing receipt with OCR..."
            );

            const ocrReceipt =
                await uploadReceipt(
                    fileToUpload,
                    userId,
                    token
                );

            // The OCR result is NOT saved yet.
            // Send it to the parent so the edit/confirmation
            // popup can be shown first.
            onReceiptProcessed(ocrReceipt);

            setSelectedFile(null);

            if (fileInputRef.current) {
                fileInputRef.current.value = "";
            }
        } catch (error) {
            console.error(
                "Image upload/conversion error:",
                error
            );

            if (error instanceof Error) {
                alert(error.message);
            } else {
                alert(
                    "Failed to upload receipt image."
                );
            }
        } finally {
            setIsUploading(false);
            setStatusMessage("");
        }
    };

    return (
        <section className="mb-8 rounded-xl border border-gray-200 bg-white p-6 shadow-sm">
            <h3 className="mb-4 text-lg font-semibold text-gray-900">
                📷 Upload Receipt Image
            </h3>

            <form
                onSubmit={handleSubmit}
                className="space-y-4"
            >
                <input
                    ref={fileInputRef}
                    type="file"
                    accept="image/*,.heic,.HEIC"
                    onChange={handleFileChange}
                    disabled={isUploading}
                    className="block w-full rounded-lg border border-gray-300 bg-white px-4 py-3 text-sm text-gray-700 file:mr-4 file:rounded-md file:border-0 file:bg-indigo-50 file:px-4 file:py-2 file:font-medium file:text-indigo-700 hover:file:bg-indigo-100"
                />

                <button
                    type="submit"
                    disabled={
                        !selectedFile ||
                        isUploading
                    }
                    className="rounded-lg bg-indigo-600 px-5 py-3 font-semibold text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {isUploading
                        ? "Processing..."
                        : "Upload & Process"}
                </button>
            </form>

            {isUploading && statusMessage && (
                <p className="mt-3 animate-pulse text-sm font-medium text-indigo-600">
                    {statusMessage}
                </p>
            )}

            {!isUploading && selectedFile && (
                <p className="mt-3 text-sm text-gray-500">
                    Selected: {selectedFile.name}
                </p>
            )}
        </section>
    );
}