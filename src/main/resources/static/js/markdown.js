(() => {
    const safeMarkdownUrl = (value) => {
        const href = value.trim();
        if (/^(https?:\/\/|mailto:)/i.test(href)) {
            try {
                const url = new URL(href);
                return ["http:", "https:", "mailto:"].includes(url.protocol) ? url.href : null;
            } catch (error) {
                return null;
            }
        }
        if (/^(\/|#|\.\.?\/)/.test(href) && !href.startsWith("//")) {
            return href;
        }
        return null;
    };

    const closingMarker = (text, marker, from) => {
        let index = text.indexOf(marker, from);
        while (index !== -1) {
            let slashes = 0;
            for (let cursor = index - 1; cursor >= 0 && text[cursor] === "\\"; cursor -= 1) {
                slashes += 1;
            }
            if (slashes % 2 === 0) {
                return index;
            }
            index = text.indexOf(marker, index + marker.length);
        }
        return -1;
    };

    const renderInline = (container, text, depth = 0) => {
        if (depth > 8) {
            container.appendChild(document.createTextNode(text));
            return;
        }
        let buffer = "";
        const flush = () => {
            if (buffer) {
                container.appendChild(document.createTextNode(buffer));
                buffer = "";
            }
        };
        const markers = [
            { token: "**", tag: "strong" },
            { token: "__", tag: "strong" },
            { token: "~~", tag: "del" },
            { token: "`", tag: "code" },
            { token: "*", tag: "em" },
            { token: "_", tag: "em" },
        ];

        for (let index = 0; index < text.length;) {
            if (text[index] === "\\" && index + 1 < text.length) {
                buffer += text[index + 1];
                index += 2;
                continue;
            }
            if (text[index] === "\n") {
                flush();
                container.appendChild(document.createElement("br"));
                index += 1;
                continue;
            }
            if (text[index] === "[") {
                const separator = text.indexOf("](", index + 1);
                const end = separator === -1 ? -1 : text.indexOf(")", separator + 2);
                if (separator > index + 1 && end > separator + 2) {
                    const href = safeMarkdownUrl(text.slice(separator + 2, end));
                    if (href) {
                        flush();
                        const link = document.createElement("a");
                        link.href = href;
                        link.target = "_blank";
                        link.rel = "noopener noreferrer";
                        renderInline(link, text.slice(index + 1, separator), depth + 1);
                        container.appendChild(link);
                        index = end + 1;
                        continue;
                    }
                }
            }

            const marker = markers.find((item) => text.startsWith(item.token, index));
            if (marker) {
                const end = closingMarker(text, marker.token, index + marker.token.length);
                if (end > index + marker.token.length) {
                    flush();
                    const element = document.createElement(marker.tag);
                    const content = text.slice(index + marker.token.length, end);
                    if (marker.tag === "code") {
                        element.textContent = content;
                    } else {
                        renderInline(element, content, depth + 1);
                    }
                    container.appendChild(element);
                    index = end + marker.token.length;
                    continue;
                }
            }
            buffer += text[index];
            index += 1;
        }
        flush();
    };

    const splitTableRow = (line) => {
        const content = line.trim().replace(/^\|/, "").replace(/\|$/, "");
        return content.split(/(?<!\\)\|/).map((cell) => cell.replace(/\\\|/g, "|").trim());
    };

    const isTableSeparator = (line) => {
        const cells = splitTableRow(line);
        return cells.length > 1 && cells.every((cell) => /^:?-{3,}:?$/.test(cell));
    };

    const isBlockStart = (lines, index) => {
        const line = lines[index];
        return /^ {0,3}(#{1,6}\s|```|~~~|>|[-*_]\s*$)/.test(line)
            || /^ {0,3}(?:-{3,}|_{3,}|\*{3,})\s*$/.test(line)
            || /^ {0,3}(?:[-+*]|\d+[.)])\s+/.test(line)
            || index + 1 < lines.length && line.includes("|") && isTableSeparator(lines[index + 1]);
    };

    const renderBlocks = (container, lines, depth = 0) => {
        if (depth > 8) {
            container.appendChild(document.createTextNode(lines.join("\n")));
            return;
        }
        for (let index = 0; index < lines.length;) {
            const line = lines[index];
            if (!line.trim()) {
                index += 1;
                continue;
            }

            const fence = line.match(/^ {0,3}(```+|~~~+)\s*([\w+-]*)\s*$/);
            if (fence) {
                const content = [];
                index += 1;
                while (index < lines.length && !new RegExp(`^ {0,3}${fence[1]}\\s*$`).test(lines[index])) {
                    content.push(lines[index]);
                    index += 1;
                }
                if (index < lines.length) {
                    index += 1;
                }
                const pre = document.createElement("pre");
                const code = document.createElement("code");
                if (fence[2] && /^[a-zA-Z0-9_+-]+$/.test(fence[2])) {
                    code.className = `language-${fence[2]}`;
                }
                code.textContent = content.join("\n");
                pre.appendChild(code);
                container.appendChild(pre);
                continue;
            }

            const heading = line.match(/^ {0,3}(#{1,6})\s+(.+?)\s*#*\s*$/);
            if (heading) {
                const element = document.createElement(`h${heading[1].length}`);
                renderInline(element, heading[2]);
                container.appendChild(element);
                index += 1;
                continue;
            }

            if (/^ {0,3}(?:-{3,}|_{3,}|\*{3,})\s*$/.test(line)) {
                container.appendChild(document.createElement("hr"));
                index += 1;
                continue;
            }

            if (/^ {0,3}>/.test(line)) {
                const quoteLines = [];
                while (index < lines.length && /^ {0,3}>/.test(lines[index])) {
                    quoteLines.push(lines[index].replace(/^ {0,3}>\s?/, ""));
                    index += 1;
                }
                const quote = document.createElement("blockquote");
                renderBlocks(quote, quoteLines, depth + 1);
                container.appendChild(quote);
                continue;
            }

            const listMatch = line.match(/^ {0,3}([-+*]|\d+[.)])\s+(.+)$/);
            if (listMatch) {
                const ordered = /^\d/.test(listMatch[1]);
                const list = document.createElement(ordered ? "ol" : "ul");
                while (index < lines.length) {
                    const item = lines[index].match(/^ {0,3}([-+*]|\d+[.)])\s+(.+)$/);
                    if (!item || /^\d/.test(item[1]) !== ordered) {
                        break;
                    }
                    const entry = document.createElement("li");
                    renderInline(entry, item[2]);
                    list.appendChild(entry);
                    index += 1;
                }
                container.appendChild(list);
                continue;
            }

            if (index + 1 < lines.length && line.includes("|") && isTableSeparator(lines[index + 1])) {
                const headers = splitTableRow(line);
                const table = document.createElement("table");
                const head = document.createElement("thead");
                const headerRow = document.createElement("tr");
                headers.forEach((value) => {
                    const cell = document.createElement("th");
                    renderInline(cell, value);
                    headerRow.appendChild(cell);
                });
                head.appendChild(headerRow);
                table.appendChild(head);
                index += 2;

                const body = document.createElement("tbody");
                while (index < lines.length && lines[index].includes("|") && lines[index].trim()) {
                    const values = splitTableRow(lines[index]);
                    const row = document.createElement("tr");
                    headers.forEach((_, cellIndex) => {
                        const cell = document.createElement("td");
                        renderInline(cell, values[cellIndex] || "");
                        row.appendChild(cell);
                    });
                    body.appendChild(row);
                    index += 1;
                }
                table.appendChild(body);
                const wrapper = document.createElement("div");
                wrapper.className = "markdown-table-scroll";
                wrapper.appendChild(table);
                container.appendChild(wrapper);
                continue;
            }

            const paragraph = [];
            while (index < lines.length && lines[index].trim() && !isBlockStart(lines, index)) {
                paragraph.push(lines[index]);
                index += 1;
            }
            if (paragraph.length === 0) {
                paragraph.push(lines[index]);
                index += 1;
            }
            const element = document.createElement("p");
            renderInline(element, paragraph.join("\n"));
            container.appendChild(element);
        }
    };

    const renderMarkdownContent = (element, text, inline = false) => {
        element.classList.add("markdown-body");
        element.replaceChildren();
        const content = text.replace(/\r\n?/g, "\n");
        if (inline) {
            renderInline(element, content);
        } else {
            renderBlocks(element, content.split("\n"));
        }
    };

    window.renderMarkdownContent = renderMarkdownContent;

    document.addEventListener("DOMContentLoaded", () => {
        document.querySelectorAll("[data-markdown]").forEach((element) => {
            renderMarkdownContent(element, element.textContent || "");
        });
        document.querySelectorAll("[data-markdown-inline]").forEach((element) => {
            renderMarkdownContent(element, element.textContent || "", true);
        });
    });
})();
