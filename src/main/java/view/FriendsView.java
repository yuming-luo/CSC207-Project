package view;

import interface_adapter.friends.FriendsController;
import interface_adapter.friends.FriendsViewModel;
import use_case.friends.FriendsInputData.Action;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/** Friends screen hosted in the application's JavaFX navigation. */
public final class FriendsView extends JPanel {
    private final JTextField query = new JTextField(16);
    private final JList<String> results = newList("Search results");
    private final JList<String> incoming = newList("Incoming");
    private final JList<String> outgoing = newList("Outgoing");
    private final JList<String> friends = newList("Friends");
    private final JLabel message = new JLabel(" ");

    public FriendsView(FriendsController controller, FriendsViewModel viewModel) {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton search = new JButton("Search");
        search.addActionListener(event -> controller.execute(Action.SEARCH, query.getText()));
        query.addActionListener(event -> controller.execute(Action.SEARCH, query.getText()));
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(event -> controller.execute(Action.REFRESH, ""));
        JLabel label = new JLabel("Username");
        label.setLabelFor(query);
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEADING));
        searchBar.add(label);
        searchBar.add(query);
        searchBar.add(search);
        searchBar.add(refresh);
        add(searchBar, BorderLayout.NORTH);

        JPanel sections = new JPanel(new GridLayout(2, 2, 8, 8));
        sections.add(section("Search results", results,
                actionButton("Send request", results, controller, Action.SEND)));
        sections.add(section("Friends", friends,
                actionButton("Remove", friends, controller, Action.REMOVE)));
        sections.add(section("Incoming requests", incoming,
                actionButton("Accept", incoming, controller, Action.ACCEPT),
                actionButton("Decline", incoming, controller, Action.DECLINE)));
        sections.add(section("Outgoing requests", outgoing));
        add(sections, BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);

        viewModel.addPropertyChangeListener(event -> render(viewModel));
        controller.execute(Action.REFRESH, "");
    }

    private static JList<String> newList(String name) {
        JList<String> list = new JList<>();
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.getAccessibleContext().setAccessibleName(name);
        return list;
    }

    private static JPanel section(String title, JList<String> list, JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (JButton button : buttons) {
            actions.add(button);
        }
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private static JButton actionButton(String name, JList<String> list, FriendsController controller, Action action) {
        JButton button = new JButton(name);
        button.setEnabled(false);
        list.addListSelectionListener(event -> button.setEnabled(list.getSelectedValue() != null));
        button.addActionListener(event -> {
            String username = list.getSelectedValue();
            if (username != null) {
                controller.execute(action, username);
            }
        });
        return button;
    }

    private void render(FriendsViewModel viewModel) {
        update(results, viewModel.getSearchResults());
        update(incoming, viewModel.getIncoming());
        update(outgoing, viewModel.getOutgoing());
        update(friends, viewModel.getFriends());
        message.setText(viewModel.getMessage().isEmpty() ? " " : viewModel.getMessage());
        message.setForeground(viewModel.isError() ? new Color(155, 31, 31) : getForeground());
    }

    private static void update(JList<String> list, List<String> values) {
        String selected = list.getSelectedValue();
        list.setListData(values.toArray(new String[0]));
        list.setSelectedValue(selected, false);
    }
}
